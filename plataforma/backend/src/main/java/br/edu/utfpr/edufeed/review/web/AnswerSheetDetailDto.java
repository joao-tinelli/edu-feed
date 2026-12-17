package br.edu.utfpr.edufeed.review.web;

import java.time.Instant;
import java.util.List;

import br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus;

public record AnswerSheetDetailDto(
        Long id,
        Long assessmentId,
        String assessmentTitle,
        Long classroomId,
        String classroomName,
        String classroomTerm,
        String originalFilename,
        String imageMime,
        AnswerSheetStatus status,
        int attempts,
        String lastError,
        Long studentId,
        String studentName,
        String studentRa,
        String raFinal,
        Integer score,
        String reviewedByName,
        Instant reviewedAt,
        Instant publishedAt,
        Instant createdAt,
        SheetReadingDto reading,
        List<ReviewFlagDto> sheetFlags,
        List<SheetQuestionReviewDto> questions,
        boolean canMarkReviewed,
        List<String> reviewBlockers,
        Long previousSheetId,
        Long nextSheetId,
        Long nextPendingSheetId
) {
}
