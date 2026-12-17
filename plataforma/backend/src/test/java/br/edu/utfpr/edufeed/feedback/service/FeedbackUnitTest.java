package br.edu.utfpr.edufeed.feedback.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import br.edu.utfpr.edufeed.feedback.service.DeterministicFeedbackBuilder.OptionContent;
import br.edu.utfpr.edufeed.feedback.service.FeedbackCoherenceChecker.CoherenceCheckResult;
import br.edu.utfpr.edufeed.feedback.service.FeedbackPromptRenderer.QuestionPromptSpec;
import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.vlm.service.FeedbackVlmOutputParser;
import br.edu.utfpr.edufeed.vlm.service.FeedbackVlmOutputParser.ParsedFeedbackItem;
import br.edu.utfpr.edufeed.vlm.service.FeedbackVlmOutputParser.ParsedFeedbackOutput;
import br.edu.utfpr.edufeed.vlm.service.PromptTemplateService;
import br.edu.utfpr.edufeed.vlm.service.ReadingVlmOutputParser;
import br.edu.utfpr.edufeed.vlm.service.VlmJsonValidator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FeedbackUnitTest {

    private ObjectMapper objectMapper;
    private LayoutSpec layoutSpec;
    private DeterministicFeedbackBuilder deterministicBuilder;
    private FeedbackPromptRenderer promptRenderer;
    private FeedbackVlmOutputParser outputParser;
    private FeedbackCoherenceChecker coherenceChecker;
    private List<QuestionPromptSpec> fictionalQuestions;

    @BeforeEach
    void setUp() throws IOException {
        objectMapper = new ObjectMapper();
        layoutSpec = new LayoutSpec.LayoutSpecConfig().layoutSpec(objectMapper);
        deterministicBuilder = new DeterministicFeedbackBuilder();
        promptRenderer = new FeedbackPromptRenderer(new PromptTemplateService(), layoutSpec);
        outputParser = new FeedbackVlmOutputParser(
                objectMapper,
                new VlmJsonValidator(objectMapper),
                layoutSpec);
        coherenceChecker = new FeedbackCoherenceChecker();
        fictionalQuestions = loadFictionalQuestions();
    }

    @Test
    void ca15_1_deterministicBlockMatchesFixtureByteForByteAndLabelsCorretaOnlyOnOfficialOptionForAllMarks()
            throws IOException {
        String expectedFixture = Files.readString(
                Path.of("src/test/resources/fixtures/bloco_deterministico_q3_marcada_A.txt"),
                StandardCharsets.UTF_8);

        QuestionPromptSpec q3 = fictionalQuestions.get(2);
        String actualQ3MarkA = deterministicBuilder.buildQuestionBlock(
                q3.number(),
                q3.statement(),
                q3.correctOption(),
                q3.optionsByLetter(),
                Mark.A);

        assertThat(actualQ3MarkA).isEqualTo(expectedFixture);

        // Para todas as 10 questões e todas as 8 marcações possíveis, "Correta" aparece somente na alternativa oficial
        for (QuestionPromptSpec q : fictionalQuestions) {
            for (Mark mark : Mark.values()) {
                String block = deterministicBuilder.buildQuestionBlock(
                        q.number(),
                        q.statement(),
                        q.correctOption(),
                        q.optionsByLetter(),
                        mark);
                String[] lines = block.split("\n");
                assertThat(lines).hasSize(7);

                for (String letter : List.of("A", "B", "C", "D", "E")) {
                    String optionLine = java.util.Arrays.stream(lines)
                            .filter(l -> l.startsWith(letter + ") "))
                            .findFirst()
                            .orElseThrow();
                    boolean labeledCorrect = optionLine.contains(" — Correta. ");
                    boolean labeledWrong = optionLine.contains(" — Errada. ");
                    if (letter.equals(q.correctOption())) {
                        assertThat(labeledCorrect)
                                .as("Q%d mark=%s alt=%s deve ser Correta", q.number(), mark, letter)
                                .isTrue();
                        assertThat(labeledWrong).isFalse();
                    } else {
                        assertThat(labeledCorrect)
                                .as("Q%d mark=%s alt=%s NÃO pode ser Correta", q.number(), mark, letter)
                                .isFalse();
                        assertThat(labeledWrong).isTrue();
                    }
                }
            }
        }
    }

    @Test
    void ca15_2_goldenFeedbackPromptMatchesRenderedFixtureAndSha256FromHashesJson() throws IOException {
        JsonNode hashes = objectMapper.readTree(
                Files.readString(Path.of("src/test/resources/fixtures/hashes.json"), StandardCharsets.UTF_8));
        JsonNode fbHashNode = hashes.get("prompt_feedback_v1_exemplo.rendered.txt");
        String expectedSha256 = fbHashNode.get("sha256").asText();

        List<Mark> inputMarks = new ArrayList<>(10);
        for (JsonNode m : fbHashNode.get("entrada_marcadas")) {
            inputMarks.add(ReadingVlmOutputParser.mapPromptMarkToDomain(m.asText()));
        }

        String rendered = promptRenderer.renderPromptFromSpecs(fictionalQuestions, inputMarks);
        String expectedGolden = Files.readString(
                Path.of("src/test/resources/fixtures/prompt_feedback_v1_exemplo.rendered.txt"),
                StandardCharsets.UTF_8);

        assertThat(rendered).isEqualTo(expectedGolden);
        assertThat(PromptTemplateService.sha256Hex(rendered)).isEqualTo(expectedSha256);
    }

    @Test
    void ca15_4_and_ca15_5_coherenceCheckerDetectsFalsePraiseForbiddenLetterAndMismatchedMetadata() {
        // CA-15.4: afirma "Parabéns, você acertou!" numa questão errada (marcada B, correta E)
        ParsedFeedbackItem falsePraise = new ParsedFeedbackItem(
                2,
                "B",
                "E",
                "ERROU",
                "Parabéns, você acertou! A alternativa B está errada; a correta é a E.");
        CoherenceCheckResult resPraise = coherenceChecker.checkItem(falsePraise, Mark.B, "E");
        assertThat(resPraise.coherent()).isFalse();
        assertThat(resPraise.assertionConsistent()).isFalse();

        // CA-15.5: cita alternativa não permitida (D) quando marcada=B e correta=E
        ParsedFeedbackItem forbiddenLetter = new ParsedFeedbackItem(
                2,
                "B",
                "E",
                "ERROU",
                "A alternativa B está errada. A alternativa D também não serve; revise a alternativa E.");
        CoherenceCheckResult resForbidden = coherenceChecker.checkItem(forbiddenLetter, Mark.B, "E");
        assertThat(resForbidden.coherent()).isFalse();
        assertThat(resForbidden.lettersAllowed()).isFalse();
        assertThat(resForbidden.forbiddenLettersCited()).containsExactly("D");

        // Em SEM_RESPOSTA (BRANCO), somente a alternativa correta pode ser citada
        ParsedFeedbackItem blankCitingExtra = new ParsedFeedbackItem(
                10,
                "BRANCO",
                "A",
                "SEM_RESPOSTA",
                "Sua resposta ficou em branco; não confunda com (C). A correta é a A.");
        CoherenceCheckResult resBlankExtra = coherenceChecker.checkItem(blankCitingExtra, Mark.BLANK, "A");
        assertThat(resBlankExtra.coherent()).isFalse();
        assertThat(resBlankExtra.forbiddenLettersCited()).containsExactly("C");

        // Afirmar erro numa questão acertada também é incoerente
        ParsedFeedbackItem claimsWrongOnCorrect = new ParsedFeedbackItem(
                1,
                "C",
                "C",
                "ACERTOU",
                "Você errou esta questão, pois a alternativa C é a correta.");
        assertThat(coherenceChecker.checkItem(claimsWrongOnCorrect, Mark.C, "C").coherent()).isFalse();

        // Item coerente: só cita B e E e não contradiz o resultado ERROU
        ParsedFeedbackItem coherentItem = new ParsedFeedbackItem(
                2,
                "B",
                "E",
                "ERROU",
                "A alternativa B está errada porque remove por prioridade. A correta é a E; revise pilhas.");
        CoherenceCheckResult resOk = coherenceChecker.checkItem(coherentItem, Mark.B, "E");
        assertThat(resOk.coherent()).isTrue();
    }

    @Test
    void ca15_7_tolerantExtractorAcceptsTextKeyAndMissingEnvelopeButRejectsInvalidOutcomeValues()
            throws Exception {
        // 1) Item usando a chave "text" em vez de "texto" -> aceito
        ObjectNode withTextKeyRoot = objectMapper.createObjectNode();
        ArrayNode arr1 = withTextKeyRoot.putArray("feedbacks");
        for (int q = 1; q <= 10; q++) {
            ObjectNode item = arr1.addObject();
            item.put("questao", q);
            item.put("marcada", "A");
            item.put("correta", "A");
            item.put("resultado", "ACERTOU");
            if (q == 4) {
                item.put("text", "Parágrafo com chave em inglês na questão 4.");
            } else {
                item.put("texto", "Parágrafo normal " + q + ".");
            }
        }
        ParsedFeedbackOutput parsedTextKey = outputParser.parse(objectMapper.writeValueAsString(withTextKeyRoot));
        assertThat(parsedTextKey.jsonValid()).isTrue();
        assertThat(parsedTextKey.structuralCorrections()).contains("text->texto");
        assertThat(parsedTextKey.items().get(3).paragraph())
                .isEqualTo("Parágrafo com chave em inglês na questão 4.");

        // 2) Lista sem o envelope {"feedbacks": ...} -> aceito
        ArrayNode bareList = objectMapper.createArrayNode();
        for (int q = 1; q <= 10; q++) {
            ObjectNode item = bareList.addObject();
            item.put("questao", q);
            item.put("marcada", "A");
            item.put("correta", "A");
            item.put("resultado", "ACERTOU");
            item.put("texto", "Parágrafo " + q);
        }
        ParsedFeedbackOutput parsedBareList = outputParser.parse(objectMapper.writeValueAsString(bareList));
        assertThat(parsedBareList.jsonValid()).isTrue();
        assertThat(parsedBareList.structuralCorrections()).contains("envelope");
        assertThat(parsedBareList.items()).hasSize(10);

        // 3) Valor de "resultado" fora dos três permitidos -> rejeitado (valores nunca são corrigidos)
        ObjectNode invalidResultadoRoot = objectMapper.createObjectNode();
        ArrayNode arrInvalid = invalidResultadoRoot.putArray("feedbacks");
        for (int q = 1; q <= 10; q++) {
            ObjectNode item = arrInvalid.addObject();
            item.put("questao", q);
            item.put("marcada", "A");
            item.put("correta", "A");
            item.put("resultado", q == 1 ? "PARCIAL" : "ACERTOU");
            item.put("texto", "Parágrafo " + q);
        }
        ParsedFeedbackOutput parsedInvalidValue = outputParser.parse(
                objectMapper.writeValueAsString(invalidResultadoRoot));
        assertThat(parsedInvalidValue.jsonValid()).isFalse();
    }

    private List<QuestionPromptSpec> loadFictionalQuestions() throws IOException {
        JsonNode root = objectMapper.readTree(
                Files.readString(Path.of("src/test/resources/fixtures/avaliacao_ficticia_v1.json"), StandardCharsets.UTF_8));
        List<QuestionPromptSpec> list = new ArrayList<>(10);
        for (JsonNode qNode : root.get("questoes")) {
            int num = qNode.get("numero").asInt();
            String statement = qNode.get("enunciado").asText();
            String correct = qNode.get("correta").asText();
            Map<String, OptionContent> opts = new LinkedHashMap<>();
            JsonNode alts = qNode.get("alternativas");
            for (String letter : List.of("A", "B", "C", "D", "E")) {
                JsonNode alt = alts.get(letter);
                opts.put(letter, new OptionContent(
                        alt.get("texto").asText(),
                        alt.get("justificativa").asText()));
            }
            list.add(new QuestionPromptSpec(num, statement, correct, opts));
        }
        return list;
    }
}
