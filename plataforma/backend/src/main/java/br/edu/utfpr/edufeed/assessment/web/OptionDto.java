package br.edu.utfpr.edufeed.assessment.web;

import br.edu.utfpr.edufeed.assessment.domain.JustificationStatus;

public record OptionDto(
        Long id,
        String letter,
        String text,
        String justification,
        JustificationStatus justificationStatus,
        Long draftVlmCallId
) {
}
