package br.edu.utfpr.edufeed.assessment.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.edu.utfpr.edufeed.assessment.domain.JustificationStatus;
import br.edu.utfpr.edufeed.assessment.domain.Option;
import br.edu.utfpr.edufeed.assessment.domain.Question;
import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import org.springframework.stereotype.Component;

/**
 * Calcula a lista detalhada em português do que falta para uma avaliação poder ser marcada como {@code READY} (CA-12.2).
 */
@Component
public class AssessmentCompletenessValidator {

    private final LayoutSpec layoutSpec;

    public AssessmentCompletenessValidator(LayoutSpec layoutSpec) {
        this.layoutSpec = layoutSpec;
    }

    public List<String> findMissingItems(List<Question> questions) {
        List<String> missing = new ArrayList<>();
        Map<Integer, Question> byNumber = questions.stream()
                .collect(Collectors.toMap(Question::getNumber, Function.identity(), (a, b) -> a));

        for (int n = 1; n <= layoutSpec.questionCount(); n++) {
            Question question = byNumber.get(n);
            if (question == null) {
                missing.add("Questão " + n + ": ausente na avaliação.");
                continue;
            }
            if (question.getStatement() == null || question.getStatement().isBlank()) {
                missing.add("Questão " + n + ": enunciado não preenchido.");
            }
            if (question.getCorrectOption() == null
                    || !layoutSpec.options().contains(question.getCorrectOption())) {
                missing.add("Questão " + n + ": alternativa correta não definida.");
            }

            Map<String, Option> optionsByLetter = question.getOptions().stream()
                    .collect(Collectors.toMap(Option::getLetter, Function.identity(), (a, b) -> a));

            List<String> emptyTexts = new ArrayList<>();
            List<String> emptyJustifications = new ArrayList<>();
            List<String> unapprovedJustifications = new ArrayList<>();

            for (String letter : layoutSpec.options()) {
                Option opt = optionsByLetter.get(letter);
                if (opt == null || opt.getText() == null || opt.getText().isBlank()) {
                    emptyTexts.add(letter);
                }
                if (opt == null || opt.getJustification() == null || opt.getJustification().isBlank()) {
                    emptyJustifications.add(letter);
                } else if (opt.getJustificationStatus() != JustificationStatus.APPROVED) {
                    unapprovedJustifications.add(letter);
                }
            }

            if (!emptyTexts.isEmpty()) {
                missing.add("Questão " + n + ": texto não preenchido nas alternativas "
                        + String.join(", ", emptyTexts) + ".");
            }
            if (!emptyJustifications.isEmpty()) {
                missing.add("Questão " + n + ": justificativa não preenchida nas alternativas "
                        + String.join(", ", emptyJustifications) + ".");
            }
            if (!unapprovedJustifications.isEmpty()) {
                missing.add("Questão " + n + ": justificativa pendente de aprovação nas alternativas "
                        + String.join(", ", unapprovedJustifications) + ".");
            }
        }
        return List.copyOf(missing);
    }
}
