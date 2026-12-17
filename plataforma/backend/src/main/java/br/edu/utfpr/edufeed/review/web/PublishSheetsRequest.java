package br.edu.utfpr.edufeed.review.web;

import java.util.List;

public record PublishSheetsRequest(
        List<Long> sheetIds
) {
}
