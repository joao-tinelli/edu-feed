package br.edu.utfpr.edufeed.classroom.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateStudentRequest(
        @NotBlank(message = "Informe o nome do aluno.")
        @Size(max = 150, message = "O nome do aluno deve ter no máximo 150 caracteres.")
        String name,

        @NotBlank(message = "Informe o RA do aluno.")
        @Pattern(regexp = "^[0-9]{7}$", message = "O RA deve conter exatamente 7 dígitos numéricos.")
        String ra,

        Boolean confirmRaChange
) {
}
