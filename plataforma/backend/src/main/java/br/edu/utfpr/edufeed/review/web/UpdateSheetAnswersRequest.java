package br.edu.utfpr.edufeed.review.web;

import java.util.List;

import br.edu.utfpr.edufeed.reading.domain.Mark;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateSheetAnswersRequest(
        Long studentId,
        @Valid List<QuestionMarkInput> answers
) {
    public record QuestionMarkInput(
            @NotNull(message = "Informe o número da questão.")
            @Min(value = 1, message = "O número da questão deve estar entre 1 e 10.")
            @Max(value = 10, message = "O número da questão deve estar entre 1 e 10.")
            Integer questionNumber,
            @NotNull(message = "Informe a marcação da questão.")
            Mark mark
    ) {
    }
}
