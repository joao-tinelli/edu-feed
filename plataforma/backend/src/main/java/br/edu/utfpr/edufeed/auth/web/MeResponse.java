package br.edu.utfpr.edufeed.auth.web;

import br.edu.utfpr.edufeed.auth.domain.Role;

public record MeResponse(
        Long id,
        String name,
        String email,
        Role role,
        StudentProfileDto student
) {
}
