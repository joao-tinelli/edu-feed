package br.edu.utfpr.edufeed.assessment.web;

import java.time.Instant;
import java.time.LocalDate;

import br.edu.utfpr.edufeed.assessment.domain.AssessmentStatus;

public record AssessmentSummaryDto(
        Long id,
        Long classroomId,
        String title,
        LocalDate appliedOn,
        String layoutVersion,
        AssessmentStatus status,
        long sheetCount,
        Instant createdAt
) {
}
