package br.edu.utfpr.edufeed.vlm.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;

/**
 * Extrator tolerante e validador da saída JSON de feedback pedagógico do LLM (Spec 15, CA-15.7).
 * Aplica exclusivamente correções de estrutura (lista sem envelope {@code feedbacks} e chave {@code text} → {@code texto}),
 * nunca alterando valores, e valida contra {@code schemas/esquema_feedback.json}.
 */
@Service
public class FeedbackVlmOutputParser {

    private static final String FEEDBACK_SCHEMA_RESOURCE = "esquema_feedback.json";
    private static final Pattern CODE_FENCE = Pattern.compile(
            "```(?:json)?\\s*([\\s\\S]*?)\\s*```",
            Pattern.CASE_INSENSITIVE);

    public record ParsedFeedbackItem(
            int questionNumber,
            String marked,
            String correct,
            String outcome,
            String paragraph
    ) {
    }

    public record ParsedFeedbackOutput(
            boolean jsonValid,
            List<ParsedFeedbackItem> items,
            List<String> structuralCorrections
    ) {
        public static ParsedFeedbackOutput invalidJson() {
            return new ParsedFeedbackOutput(false, List.of(), List.of());
        }
    }

    private final ObjectMapper objectMapper;
    private final VlmJsonValidator jsonValidator;
    private final LayoutSpec layoutSpec;

    public FeedbackVlmOutputParser(
            ObjectMapper objectMapper,
            VlmJsonValidator jsonValidator,
            LayoutSpec layoutSpec) {
        this.objectMapper = objectMapper;
        this.jsonValidator = jsonValidator;
        this.layoutSpec = layoutSpec;
    }

    public ParsedFeedbackOutput parse(String rawText) {
        Optional<String> candidateOpt = extractJsonOrArrayCandidate(rawText);
        if (candidateOpt.isEmpty()) {
            return ParsedFeedbackOutput.invalidJson();
        }

        JsonNode parsed;
        try {
            parsed = objectMapper.readTree(candidateOpt.get());
        } catch (IOException ex) {
            return ParsedFeedbackOutput.invalidJson();
        }

        List<String> corrections = new ArrayList<>(2);
        JsonNode normalized = normalizeStructureOnly(parsed, corrections);

        if (!jsonValidator.validateNode(normalized, FEEDBACK_SCHEMA_RESOURCE)) {
            return ParsedFeedbackOutput.invalidJson();
        }

        JsonNode feedbacks = normalized.get("feedbacks");
        if (feedbacks == null || !feedbacks.isArray() || feedbacks.size() != layoutSpec.questionCount()) {
            return ParsedFeedbackOutput.invalidJson();
        }

        Set<Integer> seenQuestions = new HashSet<>();
        List<ParsedFeedbackItem> items = new ArrayList<>(layoutSpec.questionCount());

        for (JsonNode item : feedbacks) {
            int questionNumber = item.get("questao").asInt();
            if (questionNumber < 1 || questionNumber > layoutSpec.questionCount()
                    || !seenQuestions.add(questionNumber)) {
                return ParsedFeedbackOutput.invalidJson();
            }
            items.add(new ParsedFeedbackItem(
                    questionNumber,
                    item.get("marcada").asText(),
                    item.get("correta").asText(),
                    item.get("resultado").asText(),
                    item.get("texto").asText()));
        }

        if (seenQuestions.size() != layoutSpec.questionCount()) {
            return ParsedFeedbackOutput.invalidJson();
        }

        items.sort(Comparator.comparingInt(ParsedFeedbackItem::questionNumber));
        return new ParsedFeedbackOutput(true, List.copyOf(items), List.copyOf(corrections));
    }

    private JsonNode normalizeStructureOnly(JsonNode node, List<String> corrections) {
        JsonNode root = node;
        if (root instanceof ArrayNode arrayNode) {
            ObjectNode wrapped = objectMapper.createObjectNode();
            wrapped.set("feedbacks", arrayNode);
            root = wrapped;
            corrections.add("envelope");
        }
        if (root instanceof ObjectNode objRoot && objRoot.get("feedbacks") instanceof ArrayNode feedbacksArray) {
            for (JsonNode item : feedbacksArray) {
                if (item instanceof ObjectNode objItem && !objItem.has("texto") && objItem.has("text")) {
                    JsonNode textVal = objItem.remove("text");
                    objItem.set("texto", textVal);
                    if (!corrections.contains("text->texto")) {
                        corrections.add("text->texto");
                    }
                }
            }
        }
        return root;
    }

    static Optional<String> extractJsonOrArrayCandidate(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return Optional.empty();
        }
        String trimmed = rawText.trim();
        Matcher fenceMatcher = CODE_FENCE.matcher(trimmed);
        if (fenceMatcher.find()) {
            return Optional.of(fenceMatcher.group(1).trim());
        }
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            return Optional.of(trimmed);
        }
        int firstBrace = trimmed.indexOf('{');
        int firstBracket = trimmed.indexOf('[');

        if (firstBracket >= 0 && (firstBrace < 0 || firstBracket < firstBrace)) {
            int lastBracket = trimmed.lastIndexOf(']');
            if (lastBracket > firstBracket) {
                return Optional.of(trimmed.substring(firstBracket, lastBracket + 1).trim());
            }
        }
        if (firstBrace >= 0) {
            int lastBrace = trimmed.lastIndexOf('}');
            if (lastBrace > firstBrace) {
                return Optional.of(trimmed.substring(firstBrace, lastBrace + 1).trim());
            }
        }
        return Optional.empty();
    }
}
