package br.edu.utfpr.edufeed.classroom.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClassroomRequest(
        @NotBlank(message = "Informe o nome da turma.")
        @Size(max = 150, message = "O nome da turma deve ter no máximo 150 caracteres.")
        String name,

        @NotBlank(message = "Informe o período letivo.")
        @Size(max = 30, message = "O período letivo deve ter no máximo 30 caracteres.")
        String term
) {
}
