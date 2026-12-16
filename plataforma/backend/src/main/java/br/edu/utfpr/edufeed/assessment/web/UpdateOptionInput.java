package br.edu.utfpr.edufeed.assessment.web;

import jakarta.validation.constraints.NotNull;

public record UpdateOptionInput(
        @NotNull(message = "Informe a letra da alternativa.")
        String letter,
        String text,
        String justification
) {
}
