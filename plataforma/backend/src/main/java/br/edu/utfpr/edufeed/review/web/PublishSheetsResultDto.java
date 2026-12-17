package br.edu.utfpr.edufeed.review.web;

import java.util.List;

public record PublishSheetsResultDto(
        int publishedCount,
        int skippedCount,
        List<Long> publishedSheetIds,
        List<SkippedPublishSheetDto> skipped
) {
}
