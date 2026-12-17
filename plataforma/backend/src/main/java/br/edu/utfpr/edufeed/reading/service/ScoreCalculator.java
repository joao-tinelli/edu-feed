package br.edu.utfpr.edufeed.reading.service;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import br.edu.utfpr.edufeed.assessment.domain.Question;
import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.sheet.domain.SheetAnswer;
import org.springframework.stereotype.Component;

/**
 * Calcula a nota da folha de respostas na escala inteira 0–10 (Spec 14, RF11).
 * Apenas marcações A–E idênticas ao gabarito oficial pontuam; BLANK, MULTIPLE e ILLEGIBLE valem zero.
 */
@Component
public class ScoreCalculator {

    public int calculateScore(Collection<Question> questions, Collection<SheetAnswer> answers) {
        if (questions == null || questions.isEmpty() || answers == null || answers.isEmpty()) {
            return 0;
        }
        Map<Integer, String> correctByQuestion = new HashMap<>(questions.size());
        for (Question q : questions) {
            if (q.getCorrectOption() != null && !q.getCorrectOption().isBlank()) {
                correctByQuestion.put(q.getNumber(), q.getCorrectOption().trim());
            }
        }
        Map<Integer, Mark> markByQuestion = new HashMap<>(answers.size());
        for (SheetAnswer ans : answers) {
            markByQuestion.put(ans.getQuestionNumber(), ans.getMark());
        }
        return calculateScoreFromMaps(correctByQuestion, markByQuestion);
    }

    public int calculateScoreFromMaps(
            Map<Integer, String> correctOptionByQuestion,
            Map<Integer, Mark> markByQuestion) {
        if (correctOptionByQuestion == null || markByQuestion == null) {
            return 0;
        }
        int score = 0;
        for (Map.Entry<Integer, String> entry : correctOptionByQuestion.entrySet()) {
            String correct = entry.getValue();
            Mark mark = markByQuestion.get(entry.getKey());
            if (isOptionLetter(mark) && mark.name().equals(correct)) {
                score++;
            }
        }
        return score;
    }

    public static boolean isOptionLetter(Mark mark) {
        if (mark == null) {
            return false;
        }
        return switch (mark) {
            case A, B, C, D, E -> true;
            case BLANK, MULTIPLE, ILLEGIBLE -> false;
        };
    }
}
