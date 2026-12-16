package br.edu.utfpr.edufeed.sheet.web;

import java.util.List;

public record UploadBatchResultDto(
        Long batchId,
        int acceptedCount,
        int rejectedCount,
        List<AnswerSheetSummaryDto> accepted,
        List<UploadRejectedFileDto> rejected
) {
}
