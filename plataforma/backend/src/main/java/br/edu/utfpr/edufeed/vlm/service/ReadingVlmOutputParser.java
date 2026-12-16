package br.edu.utfpr.edufeed.vlm.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import br.edu.utfpr.edufeed.reading.domain.Mark;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

/**
 * Interpreta a saída bruta do VLM para leitura de folha de respostas (fronteira {@code vlm/}),
 * validando contra {@code esquema_leitura.json}, verificando questões {@code 1..N} sem repetição e
 * convertendo {@code BRANCO/MULTIPLA/ILEGIVEL} para {@link Mark}.
 */
@Service
public class ReadingVlmOutputParser {

    private static final String READING_SCHEMA_RESOURCE = "esquema_leitura.json";

    public record ParsedAnswerItem(int questionNumber, Mark mark, BigDecimal confidence) {
    }

    public record ParsedReadingOutput(
            boolean jsonValid,
            String raRead,
            boolean raFormatValid,
            BigDecimal raConfidence,
            List<ParsedAnswerItem> answers
    ) {
        public static ParsedReadingOutput invalidJson() {
            return new ParsedReadingOutput(false, null, false, null, List.of());
        }
    }

    private final VlmJsonValidator jsonValidator;
    private final LayoutSpec layoutSpec;
    private final Pattern raPattern;

    public ReadingVlmOutputParser(VlmJsonValidator jsonValidator, LayoutSpec layoutSpec) {
        this.jsonValidator = jsonValidator;
        this.layoutSpec = layoutSpec;
        this.raPattern = Pattern.compile("^[0-9]{" + layoutSpec.raDigits() + "}$");
    }

    public ParsedReadingOutput parse(String rawText) {
        Optional<JsonNode> nodeOpt = jsonValidator.extractAndValidate(rawText, READING_SCHEMA_RESOURCE);
        if (nodeOpt.isEmpty()) {
            return ParsedReadingOutput.invalidJson();
        }

        JsonNode root = nodeOpt.get();
        JsonNode respostas = root.get("respostas");
        if (respostas == null || !respostas.isArray() || respostas.size() != layoutSpec.questionCount()) {
            return ParsedReadingOutput.invalidJson();
        }

        Set<Integer> seenQuestions = new HashSet<>();
        List<ParsedAnswerItem> items = new ArrayList<>(layoutSpec.questionCount());

        for (JsonNode item : respostas) {
            int questionNumber = item.get("questao").asInt();
            if (questionNumber < 1 || questionNumber > layoutSpec.questionCount()
                    || !seenQuestions.add(questionNumber)) {
                return ParsedReadingOutput.invalidJson();
            }
            Mark mark = mapPromptMarkToDomain(item.get("marcacao").asText());
            BigDecimal conf = toConfidence(item.get("confianca"));
            items.add(new ParsedAnswerItem(questionNumber, mark, conf));
        }

        if (seenQuestions.size() != layoutSpec.questionCount()) {
            return ParsedReadingOutput.invalidJson();
        }

        items.sort(Comparator.comparingInt(ParsedAnswerItem::questionNumber));
        String raRead = root.get("ra").asText();
        boolean raValid = raRead != null && raPattern.matcher(raRead).matches();
        BigDecimal raConfidence = toConfidence(root.get("ra_confianca"));

        return new ParsedReadingOutput(true, raRead, raValid, raConfidence, List.copyOf(items));
    }

    public static Mark mapPromptMarkToDomain(String promptMark) {
        return switch (promptMark) {
            case "A" -> Mark.A;
            case "B" -> Mark.B;
            case "C" -> Mark.C;
            case "D" -> Mark.D;
            case "E" -> Mark.E;
            case "BRANCO" -> Mark.BLANK;
            case "MULTIPLA" -> Mark.MULTIPLE;
            case "ILEGIVEL" -> Mark.ILLEGIBLE;
            default -> throw new IllegalArgumentException("Marcação desconhecida no JSON de leitura: " + promptMark);
        };
    }

    public static String mapDomainMarkToPrompt(Mark mark) {
        return switch (mark) {
            case A -> "A";
            case B -> "B";
            case C -> "C";
            case D -> "D";
            case E -> "E";
            case BLANK -> "BRANCO";
            case MULTIPLE -> "MULTIPLA";
            case ILLEGIBLE -> "ILEGIVEL";
        };
    }

    private static BigDecimal toConfidence(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return node.decimalValue().setScale(4, RoundingMode.HALF_UP);
    }
}
