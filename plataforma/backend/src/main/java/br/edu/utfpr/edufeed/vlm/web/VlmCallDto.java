package br.edu.utfpr.edufeed.vlm.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import br.edu.utfpr.edufeed.vlm.domain.VlmOutcome;
import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;

public record VlmCallDto(
        Long id,
        Instant createdAt,
        LocalDate pacificDay,
        VlmPurpose purpose,
        Long answerSheetId,
        String provider,
        String modelRequested,
        String modelVersion,
        String promptVersion,
        String promptHash,
        int attempt,
        Integer httpStatus,
        VlmOutcome outcome,
        Boolean jsonValid,
        long latencyMs,
        Integer tokensIn,
        Integer tokensOut,
        Integer tokensThinking,
        BigDecimal costUsd,
        BigDecimal costEquivalentUsd,
        String error
) {
}
