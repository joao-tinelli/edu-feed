package br.edu.utfpr.edufeed.sheet.web;

import java.time.Instant;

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
        Instant createdAt
) {
}
