package br.edu.utfpr.edufeed.review.web;

import br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus;

public record SkippedPublishSheetDto(
        Long sheetId,
        String originalFilename,
        AnswerSheetStatus status,
        String reason
) {
}
