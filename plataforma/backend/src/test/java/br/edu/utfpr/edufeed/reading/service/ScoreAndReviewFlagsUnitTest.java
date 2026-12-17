package br.edu.utfpr.edufeed.reading.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.edu.utfpr.edufeed.assessment.domain.Assessment;
import br.edu.utfpr.edufeed.assessment.domain.Question;
import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;
import br.edu.utfpr.edufeed.review.service.ReadingFlagEvaluator;
import br.edu.utfpr.edufeed.review.service.ReadingFlagEvaluator.FlagSpec;
import br.edu.utfpr.edufeed.review.service.ReadingFlagEvaluator.QuestionReadingItem;
import br.edu.utfpr.edufeed.sheet.domain.SheetAnswer;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ScoreAndReviewFlagsUnitTest {

    private static final BigDecimal THRESHOLD = new BigDecimal("0.70");
    private static final List<String> FICTIONAL_KEY = List.of(
            "C", "E", "E", "A", "E", "E", "B", "D", "C", "A");

    private final ScoreCalculator scoreCalculator = new ScoreCalculator();

    @Test
    void ca14_1_and_ca14_7_scoreCalculatorAwardsOnePointOnlyForExactOfficialOptionAndZeroForBlankMultipleIllegible() {
        List<Question> questions = buildFictionalQuestions();

        // CA-14.1: todas as 10 marcações iguais ao gabarito da avaliação fictícia -> nota 10
        List<SheetAnswer> allCorrect = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            allCorrect.add(SheetAnswer.fromVlm(null, i + 1, Mark.valueOf(FICTIONAL_KEY.get(i)), Instant.now()));
        }
        assertThat(scoreCalculator.calculateScore(questions, allCorrect)).isEqualTo(10);

        // CA-14.7: BLANK, MULTIPLE, ILLEGIBLE e alternativa errada valem zero
        Map<Integer, String> keyMap = new LinkedHashMap<>();
        for (int i = 0; i < 10; i++) {
            keyMap.put(i + 1, FICTIONAL_KEY.get(i));
        }
        Map<Integer, Mark> mixedMarks = new LinkedHashMap<>();
        mixedMarks.put(1, Mark.C);         // acerto (+1)
        mixedMarks.put(2, Mark.BLANK);     // em branco (0)
        mixedMarks.put(3, Mark.MULTIPLE);  // múltipla (0)
        mixedMarks.put(4, Mark.ILLEGIBLE); // ilegível (0)
        mixedMarks.put(5, Mark.A);         // errada, correta E (0)
        mixedMarks.put(6, Mark.E);         // acerto (+1)
        mixedMarks.put(7, Mark.B);         // acerto (+1)
        mixedMarks.put(8, Mark.BLANK);     // em branco (0)
        mixedMarks.put(9, Mark.MULTIPLE);  // múltipla (0)
        mixedMarks.put(10, Mark.ILLEGIBLE); // ilegível (0)

        assertThat(scoreCalculator.calculateScoreFromMaps(keyMap, mixedMarks)).isEqualTo(3);
    }

    @Test
    void ca14_2_and_ca14_3_invalidRaFormatsGenerateRaInvalidAndNotFoundOrDuplicateGenerateRespectiveFlags() {
        List<QuestionReadingItem> cleanAnswers = uniformAnswers(Mark.A, new BigDecimal("0.95"));

        // CA-14.2 e CA-14.3: formato inválido (com '?' ou 8 dígitos) -> RA_INVALID
        List<FlagSpec> invalidRaFlags = ReadingFlagEvaluator.evaluate(
                true, false, new BigDecimal("0.88"), cleanAnswers, false, false, THRESHOLD);
        assertThat(invalidRaFlags).containsExactly(new FlagSpec(ReviewFlagType.RA_INVALID, null));

        // Formato válido mas RA inexistente na turma -> RA_NOT_FOUND
        List<FlagSpec> notFoundFlags = ReadingFlagEvaluator.evaluate(
                true, true, new BigDecimal("0.92"), cleanAnswers, false, false, THRESHOLD);
        assertThat(notFoundFlags).containsExactly(new FlagSpec(ReviewFlagType.RA_NOT_FOUND, null));

        // CA-14.4: aluno associado mas repetido em outra folha da avaliação -> RA_DUPLICATE
        List<FlagSpec> duplicateFlags = ReadingFlagEvaluator.evaluate(
                true, true, new BigDecimal("0.92"), cleanAnswers, true, true, THRESHOLD);
        assertThat(duplicateFlags).containsExactly(new FlagSpec(ReviewFlagType.RA_DUPLICATE, null));
    }

    @Test
    void ca14_5_invalidJsonGeneratesSingleJsonInvalidFlag() {
        List<FlagSpec> flags = ReadingFlagEvaluator.evaluate(
                false, false, null, List.of(), false, false, THRESHOLD);
        assertThat(flags).containsExactly(new FlagSpec(ReviewFlagType.JSON_INVALID, null));
    }

    @Test
    void ca14_6_and_ca14_7_confidenceThresholdBoundaryAndMarkClassFlagsExcludeBlank() {
        List<QuestionReadingItem> items = List.of(
                new QuestionReadingItem(1, Mark.A, new BigDecimal("0.65")),       // CA-14.6: < 0.70 -> LOW_CONFIDENCE
                new QuestionReadingItem(2, Mark.B, new BigDecimal("0.70")),       // CA-14.6: == 0.70 -> sem sinal
                new QuestionReadingItem(3, Mark.BLANK, new BigDecimal("0.90")),   // CA-14.7: BLANK -> sem sinal
                new QuestionReadingItem(4, Mark.MULTIPLE, new BigDecimal("0.85")), // CA-14.7: MULTIPLE -> sinal
                new QuestionReadingItem(5, Mark.ILLEGIBLE, new BigDecimal("0.80")), // CA-14.7: ILLEGIBLE -> sinal
                new QuestionReadingItem(6, Mark.C, new BigDecimal("0.95")),
                new QuestionReadingItem(7, Mark.D, new BigDecimal("0.95")),
                new QuestionReadingItem(8, Mark.E, new BigDecimal("0.95")),
                new QuestionReadingItem(9, Mark.A, new BigDecimal("0.95")),
                new QuestionReadingItem(10, Mark.B, new BigDecimal("0.95")));

        // Confiança do RA = 0.70 (no limiar exato -> sem LOW_CONFIDENCE de folha)
        List<FlagSpec> flagsAtRaBoundary = ReadingFlagEvaluator.evaluate(
                true, true, new BigDecimal("0.70"), items, true, false, THRESHOLD);
        assertThat(flagsAtRaBoundary).containsExactly(
                new FlagSpec(ReviewFlagType.LOW_CONFIDENCE, 1),
                new FlagSpec(ReviewFlagType.MULTIPLE, 4),
                new FlagSpec(ReviewFlagType.ILLEGIBLE, 5));

        // Confiança do RA = 0.69 (< 0.70 -> inclui LOW_CONFIDENCE de folha)
        List<FlagSpec> flagsBelowRaBoundary = ReadingFlagEvaluator.evaluate(
                true, true, new BigDecimal("0.69"), items, true, false, THRESHOLD);
        assertThat(flagsBelowRaBoundary).contains(new FlagSpec(ReviewFlagType.LOW_CONFIDENCE, null));
    }

    private static List<Question> buildFictionalQuestions() {
        Assessment dummy = new Assessment(null, "Fictícia", null, "1.2", Instant.now());
        List<Question> list = new ArrayList<>(10);
        for (int i = 0; i < 10; i++) {
            Question q = new Question(dummy, i + 1);
            q.setCorrectOption(FICTIONAL_KEY.get(i));
            list.add(q);
        }
        return list;
    }

    private static List<QuestionReadingItem> uniformAnswers(Mark mark, BigDecimal confidence) {
        List<QuestionReadingItem> items = new ArrayList<>(10);
        for (int q = 1; q <= 10; q++) {
            items.add(new QuestionReadingItem(q, mark, confidence));
        }
        return items;
    }
}
