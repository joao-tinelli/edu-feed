package br.edu.utfpr.edufeed.feedback.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.edu.utfpr.edufeed.assessment.domain.Option;
import br.edu.utfpr.edufeed.assessment.domain.Question;
import br.edu.utfpr.edufeed.feedback.domain.FeedbackExpectedOutcome;
import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.reading.service.ScoreCalculator;
import org.springframework.stereotype.Component;

/**
 * Monta na hora de exibir o bloco determinístico de feedback por questão (Spec 15, RF12, Parte 1).
 * Nunca é armazenado no banco e rotula como "Correta" exclusivamente a alternativa do gabarito oficial (CA-15.1).
 */
@Component
public class DeterministicFeedbackBuilder {

    private static final List<String> LETTERS = List.of("A", "B", "C", "D", "E");

    public record OptionContent(String text, String justification) {
    }

    public String buildQuestionBlock(Question question, Mark mark) {
        Map<String, OptionContent> optionsByLetter = new LinkedHashMap<>();
        for (Option opt : question.getOptions()) {
            optionsByLetter.put(opt.getLetter(), new OptionContent(opt.getText(), opt.getJustification()));
        }
        return buildQuestionBlock(
                question.getNumber(),
                question.getStatement(),
                question.getCorrectOption(),
                optionsByLetter,
                mark);
    }

    public String buildQuestionBlock(
            int questionNumber,
            String statement,
            String correctOption,
            Map<String, OptionContent> optionsByLetter,
            Mark mark) {
        StringBuilder sb = new StringBuilder(512);
        sb.append("Questão ").append(questionNumber).append(". ").append(statement).append('\n');

        if (ScoreCalculator.isOptionLetter(mark)) {
            sb.append("Sua resposta: ").append(mark.name()).append(".");
        } else {
            sb.append("Sua resposta não pôde ser considerada (")
                    .append(FeedbackExpectedOutcome.nonConsiderationReason(mark))
                    .append(").");
        }

        for (String letter : LETTERS) {
            OptionContent opt = optionsByLetter.get(letter);
            if (opt == null) {
                throw new IllegalArgumentException(
                        "Alternativa " + letter + " ausente na questão " + questionNumber);
            }
            String label = letter.equals(correctOption) ? "Correta" : "Errada";
            String pointer = (ScoreCalculator.isOptionLetter(mark) && mark.name().equals(letter))
                    ? " ← sua resposta"
                    : "";
            sb.append('\n')
                    .append(letter).append(") ")
                    .append(opt.text())
                    .append(" — ")
                    .append(label)
                    .append(". ")
                    .append(opt.justification())
                    .append(pointer);
        }

        return sb.toString();
    }
}
