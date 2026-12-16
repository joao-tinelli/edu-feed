package br.edu.utfpr.edufeed.assessment.web;

import java.util.List;

public record QuestionDto(
        Long id,
        int number,
        String statement,
        String correctOption,
        boolean justificationsApproved,
        List<OptionDto> options
) {
}
