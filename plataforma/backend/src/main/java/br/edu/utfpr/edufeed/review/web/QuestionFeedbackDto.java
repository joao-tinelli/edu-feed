package br.edu.utfpr.edufeed.review.web;

import java.time.Instant;

import br.edu.utfpr.edufeed.feedback.domain.FeedbackSource;

public record QuestionFeedbackDto(
        String paragraph,
        FeedbackSource source,
        boolean stale,
        Long vlmCallId,
        Instant updatedAt
) {
}
