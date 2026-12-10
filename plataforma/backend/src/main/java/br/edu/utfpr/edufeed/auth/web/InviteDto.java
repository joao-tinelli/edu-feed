package br.edu.utfpr.edufeed.auth.web;

import java.time.Instant;

import br.edu.utfpr.edufeed.auth.domain.InviteStatus;
import br.edu.utfpr.edufeed.auth.domain.Role;

public record InviteDto(
        Long id,
        String code,
        Role role,
        InviteStatus status,
        Instant createdAt,
        Instant expiresAt,
        Instant usedAt,
        String usedByName,
        String usedByEmail
) {
}
