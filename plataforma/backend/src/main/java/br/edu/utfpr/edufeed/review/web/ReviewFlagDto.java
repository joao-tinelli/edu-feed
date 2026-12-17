package br.edu.utfpr.edufeed.review.web;

import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;

public record ReviewFlagDto(
        Long id,
        ReviewFlagType type,
        Integer questionNumber,
        boolean resolved
) {
}
