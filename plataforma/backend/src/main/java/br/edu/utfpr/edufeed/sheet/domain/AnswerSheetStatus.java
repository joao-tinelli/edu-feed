package br.edu.utfpr.edufeed.sheet.domain;

public enum AnswerSheetStatus {
    QUEUED,
    PROCESSING,
    UNAVAILABLE,
    FAILED,
    AWAITING_REVIEW,
    REVIEWED,
    PUBLISHED
}
