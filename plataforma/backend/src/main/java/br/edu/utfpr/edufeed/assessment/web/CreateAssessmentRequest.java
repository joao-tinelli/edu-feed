package br.edu.utfpr.edufeed.assessment.web;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateAssessmentRequest(
        @NotBlank(message = "Informe o título da avaliação.")
        @Size(max = 200, message = "O título da avaliação deve ter no máximo 200 caracteres.")
        String title,
        LocalDate appliedOn
) {
}
