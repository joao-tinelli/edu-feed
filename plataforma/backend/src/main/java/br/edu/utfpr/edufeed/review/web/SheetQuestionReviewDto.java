package br.edu.utfpr.edufeed.review.web;

import java.math.BigDecimal;
import java.util.List;

import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSource;

public record SheetQuestionReviewDto(
        int questionNumber,
        String statement,
        String correctOption,
        Mark readingMark,
        BigDecimal readingConfidence,
        Mark currentMark,
        AnswerSource answerSource,
        boolean correct,
        String deterministicBlock,
        QuestionFeedbackDto feedback,
        List<ReviewFlagDto> flags
) {
}
