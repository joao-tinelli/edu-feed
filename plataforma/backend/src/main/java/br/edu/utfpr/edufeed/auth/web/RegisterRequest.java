package br.edu.utfpr.edufeed.auth.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Informe o código do convite.")
        @Size(min = 12, max = 12, message = "O código do convite deve ter 12 caracteres.")
        String code,

        @NotBlank(message = "Informe o nome completo.")
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres.")
        String name,

        @NotBlank(message = "Informe o e-mail.")
        @Email(message = "Informe um e-mail válido.")
        @Size(max = 255, message = "O e-mail deve ter no máximo 255 caracteres.")
        String email,

        @NotBlank(message = "Informe a senha.")
        @Size(min = 8, max = 128, message = "A senha deve ter entre 8 e 128 caracteres.")
        @Pattern(
                regexp = "^(?=.*[\\p{L}])(?=.*\\d).{8,128}$",
                message = "A senha deve ter pelo menos 8 caracteres, incluindo letra e número."
        )
        String password
) {
}
