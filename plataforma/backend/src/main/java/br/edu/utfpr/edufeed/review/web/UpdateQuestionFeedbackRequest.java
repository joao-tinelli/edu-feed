package br.edu.utfpr.edufeed.review.web;

import jakarta.validation.constraints.NotBlank;

public record UpdateQuestionFeedbackRequest(
        @NotBlank(message = "O parágrafo de feedback não pode ficar vazio.")
        String paragraph
) {
}
