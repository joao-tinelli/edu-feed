package br.edu.utfpr.edufeed.auth.service;

import br.edu.utfpr.edufeed.auth.domain.Role;

public record AuthenticatedUser(
        Long id,
        String email,
        String name,
        Role role
) {
}
