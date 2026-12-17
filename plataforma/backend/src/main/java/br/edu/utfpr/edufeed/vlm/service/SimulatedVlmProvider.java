package br.edu.utfpr.edufeed.vlm.service;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;

/**
 * Provedor VLM simulado para desenvolvimento sem chave de API e testes automatizados sem rede (CA-13.1, CA-13.4).
 */
public class SimulatedVlmProvider implements VlmProvider {

    private static final String GABARITO_REAL_RESOURCE = "fixtures/imagens/gabarito_real.json";
    private static final Pattern CORRECT_OPTION_LINE = Pattern.compile("Alternativa correta:\\s*([A-E])");
    private static final List<String> PROMPT_CLASSES = List.of(
            "A", "B", "C", "D", "E", "BRANCO", "MULTIPLA", "ILEGIVEL");

    public record KnownImageGroundTruth(String id, String ra, List<String> classes) {
    }

    private sealed interface ScriptedAction permits ScriptedText, ScriptedFailure {
    }

    private record ScriptedText(String rawOutput) implements ScriptedAction {
    }

    private record ScriptedFailure(VlmProviderException exception) implements ScriptedAction {
    }

    private final ObjectMapper objectMapper;
    private final Map<String, KnownImageGroundTruth> knownBySha256;
    private final ConcurrentLinkedQueue<ScriptedAction> scriptedQueue = new ConcurrentLinkedQueue<>();
    private final ConcurrentHashMap<VlmPurpose, ConcurrentLinkedQueue<ScriptedAction>> purposeQueues =
            new ConcurrentHashMap<>();
    private final AtomicReference<VlmProviderException> persistentFailure = new AtomicReference<>();

    public SimulatedVlmProvider(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.knownBySha256 = loadKnownImages(objectMapper);
    }

    public void enqueueRawOutput(String rawOutput) {
        scriptedQueue.add(new ScriptedText(rawOutput));
    }

    public void enqueueFailure(VlmProviderException exception) {
        scriptedQueue.add(new ScriptedFailure(exception));
    }

    public void enqueueRawOutputForPurpose(VlmPurpose purpose, String rawOutput) {
        purposeQueues.computeIfAbsent(purpose, p -> new ConcurrentLinkedQueue<>())
                .add(new ScriptedText(rawOutput));
    }

    public void enqueueFailureForPurpose(VlmPurpose purpose, VlmProviderException exception) {
        purposeQueues.computeIfAbsent(purpose, p -> new ConcurrentLinkedQueue<>())
                .add(new ScriptedFailure(exception));
    }

    public void setPersistentFailure(VlmProviderException exception) {
        persistentFailure.set(exception);
    }

    public void clearScriptedActions() {
        scriptedQueue.clear();
        purposeQueues.clear();
        persistentFailure.set(null);
    }

    @Override
    public String providerName() {
        return "simulated";
    }

    @Override
    public VlmResponse generate(VlmRequest request) {
        VlmProviderException alwaysFail = persistentFailure.get();
        if (alwaysFail != null) {
            throw alwaysFail;
        }

        ConcurrentLinkedQueue<ScriptedAction> forPurpose = purposeQueues.get(request.purpose());
        ScriptedAction scripted = (forPurpose != null) ? forPurpose.poll() : null;
        if (scripted == null) {
            scripted = scriptedQueue.poll();
        }
        if (scripted instanceof ScriptedFailure failure) {
            throw failure.exception();
        }
        if (scripted instanceof ScriptedText text) {
            return buildResponse(request.model(), text.rawOutput(), request.imageBytes() != null ? 1500 : 320);
        }

        return switch (request.purpose()) {
            case JUSTIFICATION_DRAFT -> buildResponse(
                    request.model(),
                    buildJustificationDraftJson(request.prompt()),
                    180);
            case READING -> buildResponse(
                    request.model(),
                    buildReadingJson(request.imageBytes()),
                    1500);
            case FEEDBACK -> buildResponse(
                    request.model(),
                    buildFeedbackJson(request.prompt()),
                    1800);
        };
    }

    private String buildReadingJson(byte[] imageBytes) {
        byte[] safeBytes = imageBytes == null ? new byte[0] : imageBytes;
        byte[] digest = sha256(safeBytes);
        String shaHex = HexFormat.of().formatHex(digest);

        KnownImageGroundTruth known = knownBySha256.get(shaHex);
        String ra;
        List<String> classes;
        if (known != null) {
            ra = known.ra();
            classes = known.classes();
        } else {
            ra = deriveDeterministicRa(digest);
            classes = deriveDeterministicClasses(digest);
        }

        List<Map<String, Object>> respostas = new ArrayList<>(10);
        for (int i = 0; i < 10; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("questao", i + 1);
            item.put("marcacao", classes.get(i));
            item.put("confianca", 0.95);
            respostas.add(item);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("ra", ra);
        payload.put("ra_confianca", 0.96);
        payload.put("respostas", respostas);

        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String deriveDeterministicRa(byte[] digest) {
        StringBuilder sb = new StringBuilder(7);
        for (int i = 0; i < 7; i++) {
            int unsigned = Byte.toUnsignedInt(digest[i]);
            sb.append(unsigned % 10);
        }
        return sb.toString();
    }

    private static List<String> deriveDeterministicClasses(byte[] digest) {
        List<String> out = new ArrayList<>(10);
        for (int i = 0; i < 10; i++) {
            int unsigned = Byte.toUnsignedInt(digest[7 + i]);
            // Prioriza alternativas A-E na maior parte das questões derivadas do hash
            int idx = unsigned % 10 < 8 ? (unsigned % 5) : (5 + (unsigned % 3));
            out.add(PROMPT_CLASSES.get(idx));
        }
        return out;
    }

    private String buildJustificationDraftJson(String prompt) {
        String correct = "A";
        Matcher matcher = CORRECT_OPTION_LINE.matcher(prompt == null ? "" : prompt);
        if (matcher.find()) {
            correct = matcher.group(1);
        }

        Map<String, String> justifications = new LinkedHashMap<>();
        for (String letter : List.of("A", "B", "C", "D", "E")) {
            if (letter.equals(correct)) {
                justifications.put(
                        letter,
                        "A alternativa está correta porque atende integralmente ao conceito solicitado no enunciado.");
            } else {
                justifications.put(
                        letter,
                        "A alternativa está errada porque apresenta uma afirmação incompatível com a definição esperada para a alternativa " + correct + ".");
            }
        }

        try {
            return objectMapper.writeValueAsString(Map.of("justificativas", justifications));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String buildFeedbackJson(String prompt) {
        String marker = "DADOS DA PROVA DO ALUNO\n";
        int idx = prompt == null ? -1 : prompt.indexOf(marker);
        List<Map<String, Object>> feedbacks = new ArrayList<>(10);

        if (idx >= 0) {
            String dataSection = prompt.substring(idx + marker.length()).trim();
            String[] blocks = dataSection.split("\\n\\n+");
            for (String block : blocks) {
                Map<String, Object> item = parseQuestionBlockToSimulatedFeedback(block);
                if (item != null) {
                    feedbacks.add(item);
                }
            }
        }

        if (feedbacks.size() != 10) {
            feedbacks.clear();
            for (int q = 1; q <= 10; q++) {
                Map<String, Object> fallback = new LinkedHashMap<>();
                fallback.put("questao", q);
                fallback.put("marcada", "A");
                fallback.put("correta", "A");
                fallback.put("resultado", "ACERTOU");
                fallback.put("texto", "Você acertou: a alternativa A é a correta.");
                feedbacks.add(fallback);
            }
        }

        try {
            return objectMapper.writeValueAsString(Map.of("feedbacks", feedbacks));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static Map<String, Object> parseQuestionBlockToSimulatedFeedback(String block) {
        int questao = -1;
        String correta = "A";
        String justCorreta = "";
        String marcada = "A";
        String resultado = "ACERTOU";
        String motivo = "sem leitura";
        String justMarcada = "";

        for (String line : block.split("\\n")) {
            if (line.startsWith("Questão ")) {
                try {
                    questao = Integer.parseInt(line.substring("Questão ".length()).trim());
                } catch (NumberFormatException ignored) {
                    return null;
                }
            } else if (line.startsWith("Correta: ")) {
                String rest = line.substring("Correta: ".length());
                if (rest.length() >= 2 && rest.charAt(1) == ')') {
                    correta = rest.substring(0, 1);
                }
                int jIdx = rest.indexOf("— justificativa: ");
                if (jIdx >= 0) {
                    justCorreta = rest.substring(jIdx + "— justificativa: ".length()).trim();
                }
            } else if (line.startsWith("Marcada: ")) {
                marcada = line.substring("Marcada: ".length()).trim();
            } else if (line.startsWith("Situação: ")) {
                String rest = line.substring("Situação: ".length()).trim();
                int paren = rest.indexOf(" (");
                if (paren >= 0 && rest.endsWith(")")) {
                    resultado = rest.substring(0, paren).trim();
                    motivo = rest.substring(paren + 2, rest.length() - 1).trim();
                } else {
                    resultado = rest;
                }
            } else if (line.startsWith("Justificativa da marcada: ")) {
                String rest = line.substring("Justificativa da marcada: ".length());
                int dash = rest.indexOf(" — ");
                if (dash >= 0) {
                    justMarcada = rest.substring(dash + 3).trim();
                }
            }
        }

        if (questao < 1) {
            return null;
        }

        String texto = switch (resultado) {
            case "ACERTOU" -> "Você acertou: a alternativa " + correta + " é a correta. " + justCorreta;
            case "ERROU" -> "A alternativa " + marcada + " está errada. " + justMarcada
                    + " A correta é a " + correta + "; revise o conteúdo.";
            default -> "Sua resposta não pôde ser considerada (" + motivo + "). A correta é a "
                    + correta + "; revise o conteúdo.";
        };

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("questao", questao);
        item.put("marcada", marcada);
        item.put("correta", correta);
        item.put("resultado", resultado);
        item.put("texto", texto.trim());
        return item;
    }

    private VlmResponse buildResponse(String model, String text, int inTokens) {
        int outTokens = Math.max(20, text.length() / 4);
        return new VlmResponse(
                200,
                providerName(),
                model + "-simulated",
                "sim-" + UUID.randomUUID(),
                text,
                inTokens,
                outTokens,
                8);
    }

    private static Map<String, KnownImageGroundTruth> loadKnownImages(ObjectMapper objectMapper) {
        ClassPathResource resource = new ClassPathResource(GABARITO_REAL_RESOURCE);
        if (!resource.exists()) {
            return Map.of();
        }
        try (InputStream in = resource.getInputStream()) {
            JsonNode root = objectMapper.readTree(in);
            Map<String, KnownImageGroundTruth> map = new LinkedHashMap<>();
            root.fields().forEachRemaining(entry -> {
                JsonNode val = entry.getValue();
                String sha = val.get("sha256").asText();
                String ra = val.get("ra").asText();
                List<String> classes = new ArrayList<>(10);
                for (JsonNode cl : val.get("classes")) {
                    classes.add(cl.asText());
                }
                map.put(sha, new KnownImageGroundTruth(entry.getKey(), ra, List.copyOf(classes)));
            });
            return Map.copyOf(map);
        } catch (IOException ex) {
            throw new IllegalStateException("Falha ao carregar " + GABARITO_REAL_RESOURCE, ex);
        }
    }

    private static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
