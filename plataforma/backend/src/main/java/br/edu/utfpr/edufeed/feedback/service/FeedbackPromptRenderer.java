package br.edu.utfpr.edufeed.feedback.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.edu.utfpr.edufeed.assessment.domain.Option;
import br.edu.utfpr.edufeed.assessment.domain.Question;
import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import br.edu.utfpr.edufeed.feedback.domain.FeedbackExpectedOutcome;
import br.edu.utfpr.edufeed.feedback.service.DeterministicFeedbackBuilder.OptionContent;
import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.vlm.service.PromptTemplateService;
import br.edu.utfpr.edufeed.vlm.service.ReadingVlmOutputParser;
import org.springframework.stereotype.Component;

/**
 * Renderiza o prompt {@code feedback_v1} byte a byte igual ao experimento Python (Spec 15, CA-15.2).
 */
@Component
public class FeedbackPromptRenderer {

    public static final String FEEDBACK_PROMPT_RESOURCE = "feedback_v1.template.txt";
    public static final String FEEDBACK_PROMPT_VERSION = "feedback_v1";

    public record QuestionPromptSpec(
            int number,
            String statement,
            String correctOption,
            Map<String, OptionContent> optionsByLetter
    ) {
    }

    private final PromptTemplateService promptTemplateService;
    private final LayoutSpec layoutSpec;

    public FeedbackPromptRenderer(PromptTemplateService promptTemplateService, LayoutSpec layoutSpec) {
        this.promptTemplateService = promptTemplateService;
        this.layoutSpec = layoutSpec;
    }

    public String renderPrompt(List<Question> questions, Map<Integer, Mark> marksByQuestion) {
        List<Question> sorted = questions.stream()
                .sorted(Comparator.comparingInt(Question::getNumber))
                .toList();
        List<QuestionPromptSpec> specs = new ArrayList<>(sorted.size());
        List<Mark> marks = new ArrayList<>(sorted.size());

        for (Question q : sorted) {
            Map<String, OptionContent> opts = new LinkedHashMap<>();
            for (Option opt : q.getOptions()) {
                opts.put(opt.getLetter(), new OptionContent(opt.getText(), opt.getJustification()));
            }
            specs.add(new QuestionPromptSpec(q.getNumber(), q.getStatement(), q.getCorrectOption(), opts));
            marks.add(marksByQuestion.getOrDefault(q.getNumber(), Mark.ILLEGIBLE));
        }
        return renderPromptFromSpecs(specs, marks);
    }

    public String renderPromptFromSpecs(List<QuestionPromptSpec> questions, List<Mark> marks) {
        if (questions.size() != layoutSpec.questionCount() || marks.size() != layoutSpec.questionCount()) {
            throw new IllegalArgumentException(
                    "O prompt de feedback exige exatamente " + layoutSpec.questionCount() + " questões e marcações.");
        }
        List<String> blocks = new ArrayList<>(questions.size());
        for (int i = 0; i < questions.size(); i++) {
            blocks.add(formatQuestionDescription(questions.get(i), marks.get(i)));
        }
        String questoesJoined = String.join("\n\n", blocks);
        return promptTemplateService.renderResource(
                FEEDBACK_PROMPT_RESOURCE,
                Map.of(
                        "n_questoes", String.valueOf(layoutSpec.questionCount()),
                        "questoes", questoesJoined));
    }

    private static String formatQuestionDescription(QuestionPromptSpec q, Mark mark) {
        String correct = q.correctOption();
        OptionContent correctOpt = q.optionsByLetter().get(correct);
        if (correctOpt == null) {
            throw new IllegalArgumentException(
                    "Alternativa correta " + correct + " não encontrada na questão " + q.number());
        }

        FeedbackExpectedOutcome outcome = FeedbackExpectedOutcome.fromMarkAndCorrectOption(mark, correct);
        String promptMark = ReadingVlmOutputParser.mapDomainMarkToPrompt(mark);

        List<String> lines = new ArrayList<>(6);
        lines.add("Questão " + q.number());
        lines.add("Enunciado: " + q.statement());
        lines.add("Correta: " + correct + ") " + correctOpt.text() + " — justificativa: " + correctOpt.justification());

        if (outcome == FeedbackExpectedOutcome.SEM_RESPOSTA) {
            lines.add("Marcada: " + promptMark);
            lines.add("Situação: SEM_RESPOSTA (" + FeedbackExpectedOutcome.nonConsiderationReason(mark) + ")");
        } else {
            lines.add("Situação: " + outcome.name());
            lines.add("Marcada: " + promptMark);
            if (outcome == FeedbackExpectedOutcome.ERROU) {
                OptionContent markedOpt = q.optionsByLetter().get(promptMark);
                if (markedOpt == null) {
                    throw new IllegalArgumentException(
                            "Alternativa marcada " + promptMark + " não encontrada na questão " + q.number());
                }
                lines.add("Justificativa da marcada: " + promptMark + ") " + markedOpt.text()
                        + " — " + markedOpt.justification());
            }
        }

        return String.join("\n", lines);
    }
}
