package br.edu.utfpr.edufeed.assessment.web;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import br.edu.utfpr.edufeed.assessment.domain.AssessmentStatus;

public record AssessmentDetailDto(
        Long id,
        Long classroomId,
        String classroomName,
        String classroomTerm,
        String title,
        LocalDate appliedOn,
        String layoutVersion,
        AssessmentStatus status,
        long sheetCount,
        boolean canMarkReady,
        List<String> missingItems,
        List<QuestionDto> questions,
        Instant createdAt
) {
}
