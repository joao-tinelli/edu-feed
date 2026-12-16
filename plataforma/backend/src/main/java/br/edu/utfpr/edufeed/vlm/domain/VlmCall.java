package br.edu.utfpr.edufeed.vlm.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "vlm_call")
public class VlmCall {

    public static final ZoneId PACIFIC_ZONE = ZoneId.of("America/Los_Angeles");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VlmPurpose purpose;

    @Column(name = "answer_sheet_id")
    private Long answerSheetId;

    @Column(nullable = false, length = 30)
    private String provider;

    @Column(name = "model_requested", nullable = false, length = 80)
    private String modelRequested;

    @Column(name = "model_version", length = 120)
    private String modelVersion;

    @Column(name = "response_id", length = 120)
    private String responseId;

    @Column(nullable = false, length = 20)
    private String mode = "SYNC";

    @Column(nullable = false, length = 20)
    private String tier = "FREE";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> params;

    @Column(name = "prompt_version", nullable = false, length = 50)
    private String promptVersion;

    @Column(name = "prompt_hash", nullable = false, length = 16)
    private String promptHash;

    @Column(nullable = false)
    private int attempt = 1;

    @Column(name = "http_status")
    private Integer httpStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VlmOutcome outcome;

    @Column(columnDefinition = "text")
    private String error;

    @Column(name = "raw_output", columnDefinition = "text")
    private String rawOutput;

    @Column(name = "json_valid")
    private Boolean jsonValid;

    @Column(name = "latency_ms", nullable = false)
    private long latencyMs;

    @Column(name = "tokens_in")
    private Integer tokensIn;

    @Column(name = "tokens_out")
    private Integer tokensOut;

    @Column(name = "tokens_thinking")
    private Integer tokensThinking;

    @Column(name = "cost_usd", nullable = false, precision = 12, scale = 6)
    private BigDecimal costUsd = BigDecimal.ZERO;

    @Column(name = "cost_equivalent_usd", precision = 12, scale = 6)
    private BigDecimal costEquivalentUsd;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "pacific_day", nullable = false)
    private LocalDate pacificDay;

    protected VlmCall() {
    }

    public VlmCall(
            VlmPurpose purpose,
            Long answerSheetId,
            String provider,
            String modelRequested,
            Map<String, Object> params,
            String promptVersion,
            String promptHash,
            int attempt,
            Instant createdAt) {
        this.purpose = purpose;
        this.answerSheetId = answerSheetId;
        this.provider = provider;
        this.modelRequested = modelRequested;
        this.params = params;
        this.promptVersion = promptVersion;
        this.promptHash = promptHash;
        this.attempt = attempt;
        this.createdAt = createdAt;
        this.pacificDay = LocalDate.ofInstant(createdAt, PACIFIC_ZONE);
    }

    public void completeSuccess(
            Integer httpStatus,
            String modelVersion,
            String responseId,
            String rawOutput,
            boolean jsonValid,
            long latencyMs,
            Integer tokensIn,
            Integer tokensOut,
            Integer tokensThinking,
            BigDecimal costEquivalentUsd) {
        this.httpStatus = httpStatus;
        this.outcome = VlmOutcome.OK;
        this.modelVersion = modelVersion;
        this.responseId = responseId;
        this.rawOutput = rawOutput;
        this.jsonValid = jsonValid;
        this.latencyMs = Math.max(0L, latencyMs);
        this.tokensIn = tokensIn;
        this.tokensOut = tokensOut;
        this.tokensThinking = tokensThinking;
        this.costEquivalentUsd = costEquivalentUsd;
    }

    public void completeFailure(
            Integer httpStatus,
            VlmOutcome outcome,
            String safeError,
            long latencyMs) {
        this.httpStatus = httpStatus;
        this.outcome = outcome;
        this.error = truncate(safeError, 1000);
        this.latencyMs = Math.max(0L, latencyMs);
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    public Long getId() {
        return id;
    }

    public VlmPurpose getPurpose() {
        return purpose;
    }

    public Long getAnswerSheetId() {
        return answerSheetId;
    }

    public String getProvider() {
        return provider;
    }

    public String getModelRequested() {
        return modelRequested;
    }

    public String getModelVersion() {
        return modelVersion;
    }

    public String getResponseId() {
        return responseId;
    }

    public String getPromptVersion() {
        return promptVersion;
    }

    public String getPromptHash() {
        return promptHash;
    }

    public int getAttempt() {
        return attempt;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }

    public VlmOutcome getOutcome() {
        return outcome;
    }

    public String getError() {
        return error;
    }

    public String getRawOutput() {
        return rawOutput;
    }

    public Boolean getJsonValid() {
        return jsonValid;
    }

    public long getLatencyMs() {
        return latencyMs;
    }

    public Integer getTokensIn() {
        return tokensIn;
    }

    public Integer getTokensOut() {
        return tokensOut;
    }

    public Integer getTokensThinking() {
        return tokensThinking;
    }

    public BigDecimal getCostUsd() {
        return costUsd;
    }

    public BigDecimal getCostEquivalentUsd() {
        return costEquivalentUsd;
    }

    public String getMode() {
        return mode;
    }

    public String getTier() {
        return tier;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public LocalDate getPacificDay() {
        return pacificDay;
    }
}
