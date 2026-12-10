package br.edu.utfpr.edufeed.classroom.web;

import java.time.Instant;

public record StudentInviteDto(
        Long studentId,
        String studentName,
        String ra,
        String code,
        Instant expiresAt
) {
}
