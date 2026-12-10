package br.edu.utfpr.edufeed.auth.web;

import java.time.Instant;

import br.edu.utfpr.edufeed.auth.domain.Role;

public record InvitePreviewDto(
        String code,
        Role role,
        Instant expiresAt,
        String studentName,
        String classroomName,
        String classroomTerm
) {
}
