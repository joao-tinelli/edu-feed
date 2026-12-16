package br.edu.utfpr.edufeed.vlm.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Provedor VLM simulado para desenvolvimento sem chave de API e testes automatizados sem rede.
 */
public class SimulatedVlmProvider implements VlmProvider {

    private static final Pattern CORRECT_OPTION_LINE =
            Pattern.compile("Alternativa correta:\\s*([A-E])");

    private sealed interface ScriptedAction permits ScriptedText, ScriptedFailure {
    }

    private record ScriptedText(String rawOutput) implements ScriptedAction {
    }

    private record ScriptedFailure(VlmProviderException exception) implements ScriptedAction {
    }

    private final ObjectMapper objectMapper;
    private final ConcurrentLinkedQueue<ScriptedAction> scriptedQueue = new ConcurrentLinkedQueue<>();

    public SimulatedVlmProvider(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void enqueueRawOutput(String rawOutput) {
        scriptedQueue.add(new ScriptedText(rawOutput));
    }

    public void enqueueFailure(VlmProviderException exception) {
        scriptedQueue.add(new ScriptedFailure(exception));
    }

    public void clearScriptedActions() {
        scriptedQueue.clear();
    }

    @Override
    public String providerName() {
        return "simulated";
    }

    @Override
    public VlmResponse generate(VlmRequest request) {
        ScriptedAction scripted = scriptedQueue.poll();
        if (scripted instanceof ScriptedFailure failure) {
            throw failure.exception();
        }
        if (scripted instanceof ScriptedText text) {
            return buildResponse(request.model(), text.rawOutput());
        }

        return switch (request.purpose()) {
            case JUSTIFICATION_DRAFT -> buildResponse(
                    request.model(),
                    buildJustificationDraftJson(request.prompt()));
            case READING, FEEDBACK -> buildResponse(
                    request.model(),
                    "{\"simulated\":true}");
        };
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

    private VlmResponse buildResponse(String model, String text) {
        int inTokens = 180;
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
}
