package br.edu.utfpr.edufeed.review.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.reading.domain.Reading;
import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;

/**
 * Avalia de forma pura os sinais de revisão gerados a partir de uma leitura do VLM (Spec 14, RF13).
 */
public final class ReadingFlagEvaluator {

    public record QuestionReadingItem(int questionNumber, Mark mark, BigDecimal confidence) {
    }

    public record FlagSpec(ReviewFlagType type, Integer questionNumber) {
    }

    private ReadingFlagEvaluator() {
    }

    public static List<FlagSpec> evaluate(
            Reading reading,
            boolean studentAssociated,
            boolean duplicateStudentInAssessment,
            BigDecimal confidenceThreshold) {
        List<QuestionReadingItem> items = reading.getAnswers().stream()
                .map(a -> new QuestionReadingItem(a.getQuestionNumber(), a.getMark(), a.getConfidence()))
                .toList();
        return evaluate(
                reading.isJsonValid(),
                reading.isRaFormatValid(),
                reading.getRaConfidence(),
                items,
                studentAssociated,
                duplicateStudentInAssessment,
                confidenceThreshold);
    }

    public static List<FlagSpec> evaluate(
            boolean jsonValid,
            boolean raFormatValid,
            BigDecimal raConfidence,
            List<QuestionReadingItem> answers,
            boolean studentAssociated,
            boolean duplicateStudentInAssessment,
            BigDecimal confidenceThreshold) {
        if (!jsonValid) {
            return List.of(new FlagSpec(ReviewFlagType.JSON_INVALID, null));
        }

        List<FlagSpec> flags = new ArrayList<>();

        if (!raFormatValid) {
            flags.add(new FlagSpec(ReviewFlagType.RA_INVALID, null));
        } else if (!studentAssociated) {
            flags.add(new FlagSpec(ReviewFlagType.RA_NOT_FOUND, null));
        } else if (duplicateStudentInAssessment) {
            flags.add(new FlagSpec(ReviewFlagType.RA_DUPLICATE, null));
        }

        if (isBelowThreshold(raConfidence, confidenceThreshold)) {
            flags.add(new FlagSpec(ReviewFlagType.LOW_CONFIDENCE, null));
        }

        if (answers != null) {
            List<QuestionReadingItem> sorted = answers.stream()
                    .sorted(Comparator.comparingInt(QuestionReadingItem::questionNumber))
                    .toList();
            for (QuestionReadingItem item : sorted) {
                if (item.mark() == Mark.MULTIPLE) {
                    flags.add(new FlagSpec(ReviewFlagType.MULTIPLE, item.questionNumber()));
                } else if (item.mark() == Mark.ILLEGIBLE) {
                    flags.add(new FlagSpec(ReviewFlagType.ILLEGIBLE, item.questionNumber()));
                }
                if (isBelowThreshold(item.confidence(), confidenceThreshold)) {
                    flags.add(new FlagSpec(ReviewFlagType.LOW_CONFIDENCE, item.questionNumber()));
                }
            }
        }

        return List.copyOf(flags);
    }

    private static boolean isBelowThreshold(BigDecimal confidence, BigDecimal threshold) {
        if (confidence == null || threshold == null) {
            return false;
        }
        return confidence.compareTo(threshold) < 0;
    }
}
