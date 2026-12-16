package br.edu.utfpr.edufeed.assessment.web;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record UpdateQuestionInput(
        int number,
        String statement,
        String correctOption,
        @Valid
        @NotNull(message = "Informe as alternativas da questão.")
        List<UpdateOptionInput> options
) {
}
