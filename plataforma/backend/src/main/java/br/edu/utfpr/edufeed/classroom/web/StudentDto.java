package br.edu.utfpr.edufeed.classroom.web;

import java.time.Instant;

import br.edu.utfpr.edufeed.classroom.domain.StudentAccountStatus;

public record StudentDto(
        Long id,
        Long classroomId,
        String name,
        String ra,
        StudentAccountStatus accountStatus,
        String pendingInviteCode,
        Instant pendingInviteExpiresAt,
        long associatedSheetsCount,
        Instant createdAt
) {
}
