package br.edu.utfpr.edufeed.review.web;

import java.math.BigDecimal;
import java.time.Instant;

public record SheetReadingDto(
        Long id,
        Long vlmCallId,
        boolean jsonValid,
        String raRead,
        boolean raFormatValid,
        BigDecimal raConfidence,
        Instant createdAt
) {
}
