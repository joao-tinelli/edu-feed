package br.edu.utfpr.edufeed.vlm.service;

public record VlmResponse(
        int httpStatus,
        String providerName,
        String modelVersion,
        String responseId,
        String text,
        Integer tokensIn,
        Integer tokensOut,
        Integer tokensThinking
) {
}
