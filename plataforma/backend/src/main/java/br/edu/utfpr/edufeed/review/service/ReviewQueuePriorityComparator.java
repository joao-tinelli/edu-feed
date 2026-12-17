package br.edu.utfpr.edufeed.review.service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;
import br.edu.utfpr.edufeed.sheet.web.AnswerSheetSummaryDto;

/**
 * Ordenação por prioridade da fila de revisão (Spec 16):
 * sinais de RA não resolvidos → {@code JSON_INVALID} → número de sinais (decrescente) →
 * confiança mínima (crescente) → data/ID mais recente.
 */
public final class ReviewQueuePriorityComparator implements Comparator<AnswerSheetSummaryDto> {

    public static final ReviewQueuePriorityComparator INSTANCE = new ReviewQueuePriorityComparator();

    private static final Set<ReviewFlagType> RA_FLAG_TYPES = Set.of(
            ReviewFlagType.RA_INVALID,
            ReviewFlagType.RA_NOT_FOUND,
            ReviewFlagType.RA_DUPLICATE);

    private ReviewQueuePriorityComparator() {
    }

    @Override
    public int compare(AnswerSheetSummaryDto a, AnswerSheetSummaryDto b) {
        int raCmp = Boolean.compare(hasRaFlag(b.unresolvedFlagTypes()), hasRaFlag(a.unresolvedFlagTypes()));
        if (raCmp != 0) {
            return raCmp;
        }

        int jsonCmp = Boolean.compare(
                hasFlag(b.unresolvedFlagTypes(), ReviewFlagType.JSON_INVALID),
                hasFlag(a.unresolvedFlagTypes(), ReviewFlagType.JSON_INVALID));
        if (jsonCmp != 0) {
            return jsonCmp;
        }

        int countCmp = Integer.compare(b.flagCount(), a.flagCount());
        if (countCmp != 0) {
            return countCmp;
        }

        int confCmp = compareMinConfidence(a.minConfidence(), b.minConfidence());
        if (confCmp != 0) {
            return confCmp;
        }

        if (a.createdAt() != null && b.createdAt() != null) {
            int createdCmp = b.createdAt().compareTo(a.createdAt());
            if (createdCmp != 0) {
                return createdCmp;
            }
        }
        return Long.compare(
                b.id() != null ? b.id() : 0L,
                a.id() != null ? a.id() : 0L);
    }

    private static boolean hasRaFlag(List<ReviewFlagType> flags) {
        if (flags == null || flags.isEmpty()) {
            return false;
        }
        for (ReviewFlagType f : flags) {
            if (RA_FLAG_TYPES.contains(f)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasFlag(List<ReviewFlagType> flags, ReviewFlagType target) {
        return flags != null && flags.contains(target);
    }

    private static int compareMinConfidence(BigDecimal a, BigDecimal b) {
        if (a == null && b == null) {
            return 0;
        }
        if (a == null) {
            return 1;
        }
        if (b == null) {
            return -1;
        }
        return a.compareTo(b);
    }
}
