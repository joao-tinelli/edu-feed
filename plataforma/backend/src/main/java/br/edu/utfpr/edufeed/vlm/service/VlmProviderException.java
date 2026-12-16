package br.edu.utfpr.edufeed.vlm.service;

import java.time.Duration;

import br.edu.utfpr.edufeed.vlm.domain.VlmOutcome;

public class VlmProviderException extends RuntimeException {

    private final String providerName;
    private final Integer httpStatus;
    private final VlmOutcome outcome;
    private final Duration retryDelay;

    public VlmProviderException(
            String providerName,
            Integer httpStatus,
            VlmOutcome outcome,
            String safeMessage,
            Duration retryDelay) {
        super(safeMessage);
        this.providerName = providerName;
        this.httpStatus = httpStatus;
        this.outcome = outcome;
        this.retryDelay = retryDelay;
    }

    public String getProviderName() {
        return providerName;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }

    public VlmOutcome getOutcome() {
        return outcome;
    }

    public Duration getRetryDelay() {
        return retryDelay;
    }
}
