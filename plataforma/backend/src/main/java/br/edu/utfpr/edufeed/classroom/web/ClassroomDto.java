package br.edu.utfpr.edufeed.classroom.web;

import java.time.Instant;

public record ClassroomDto(
        Long id,
        String name,
        String term,
        long studentCount,
        long assessmentCount,
        Instant createdAt
) {
}
