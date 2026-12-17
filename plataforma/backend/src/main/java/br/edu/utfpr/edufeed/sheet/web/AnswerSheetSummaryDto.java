package br.edu.utfpr.edufeed.sheet.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus;

public record AnswerSheetSummaryDto(
        Long id,
        Long assessmentId,
        Long batchId,
        String originalFilename,
        String imageKey,
        AnswerSheetStatus status,
        int attempts,
        Instant nextAttemptAt,
        String lastError,
        Long studentId,
        String studentName,
        String studentRa,
        String raRead,
        Boolean jsonValid,
        Integer score,
        int flagCount,
        List<ReviewFlagType> unresolvedFlagTypes,
        BigDecimal minConfidence,
        Instant reviewedAt,
        Instant publishedAt,
        Instant createdAt
) {
}
