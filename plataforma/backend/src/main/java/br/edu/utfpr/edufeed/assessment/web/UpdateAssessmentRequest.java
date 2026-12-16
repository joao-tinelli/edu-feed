package br.edu.utfpr.edufeed.assessment.web;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateAssessmentRequest(
        @NotBlank(message = "Informe o título da avaliação.")
        @Size(max = 200, message = "O título da avaliação deve ter no máximo 200 caracteres.")
        String title,
        LocalDate appliedOn,
        @Valid
        @NotNull(message = "Informe as questões da avaliação.")
        List<UpdateQuestionInput> questions
) {
}
