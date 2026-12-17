package br.edu.utfpr.edufeed.review.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus;
import br.edu.utfpr.edufeed.sheet.web.AnswerSheetSummaryDto;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReviewQueuePriorityComparatorTest {

    @Test
    void ordersByRaFlagsThenJsonInvalidThenFlagCountDescendingThenMinConfidenceAscending() {
        Instant t = Instant.parse("2026-12-17T12:00:00Z");

        AnswerSheetSummaryDto highConfClean = summary(
                1L, 0, List.of(), new BigDecimal("0.9600"), t);
        AnswerSheetSummaryDto lowConfClean = summary(
                2L, 0, List.of(), new BigDecimal("0.7200"), t);
        AnswerSheetSummaryDto oneQuestionFlag = summary(
                3L, 1, List.of(ReviewFlagType.LOW_CONFIDENCE), new BigDecimal("0.6500"), t);
        AnswerSheetSummaryDto threeQuestionFlags = summary(
                4L, 3, List.of(ReviewFlagType.MULTIPLE, ReviewFlagType.ILLEGIBLE, ReviewFlagType.LOW_CONFIDENCE),
                new BigDecimal("0.6800"), t);
        AnswerSheetSummaryDto jsonInvalid = summary(
                5L, 1, List.of(ReviewFlagType.JSON_INVALID), null, t);
        AnswerSheetSummaryDto raNotFound = summary(
                6L, 1, List.of(ReviewFlagType.RA_NOT_FOUND), new BigDecimal("0.9800"), t);

        List<Long> sortedIds = Stream.of(
                        highConfClean,
                        oneQuestionFlag,
                        jsonInvalid,
                        lowConfClean,
                        raNotFound,
                        threeQuestionFlags)
                .sorted(ReviewQueuePriorityComparator.INSTANCE)
                .map(AnswerSheetSummaryDto::id)
                .toList();

        assertThat(sortedIds).containsExactly(
                6L, // sinal de RA primeiro
                5L, // JSON_INVALID em seguida
                4L, // maior nº de sinais (3 > 1)
                3L, // 1 sinal > 0 sinais
                2L, // 0 sinais, menor confiança mínima (0.72 < 0.96)
                1L  // 0 sinais, maior confiança mínima (0.96)
        );
    }

    private static AnswerSheetSummaryDto summary(
            Long id,
            int flagCount,
            List<ReviewFlagType> flags,
            BigDecimal minConfidence,
            Instant createdAt) {
        return new AnswerSheetSummaryDto(
                id,
                10L,
                1L,
                "sheet_" + id + ".jpg",
                "a".repeat(64),
                AnswerSheetStatus.AWAITING_REVIEW,
                1,
                createdAt,
                null,
                null,
                null,
                null,
                "1234567",
                true,
                8,
                flagCount,
                flags,
                minConfidence,
                null,
                null,
                createdAt);
    }
}
