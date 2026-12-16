package br.edu.utfpr.edufeed.assessment.service;

import java.io.IOException;
import java.time.Instant;

import br.edu.utfpr.edufeed.assessment.domain.Assessment;
import br.edu.utfpr.edufeed.assessment.domain.Option;
import br.edu.utfpr.edufeed.assessment.domain.Question;
import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.domain.Role;
import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AssessmentCompletenessValidatorTest {

    private LayoutSpec layoutSpec;
    private AssessmentCompletenessValidator validator;

    @BeforeEach
    void setUp() throws IOException {
        layoutSpec = new LayoutSpec.LayoutSpecConfig().layoutSpec(new ObjectMapper());
        validator = new AssessmentCompletenessValidator(layoutSpec);
    }

    @Test
    void ca12_2_reportsEmptyFieldsAndUnapprovedJustificationsUntilAllApproved() {
        AppUser teacher = new AppUser("docente@utfpr.edu.br", "hash", "Docente", Role.TEACHER, Instant.now());
        Classroom classroom = new Classroom(teacher, "Algoritmos", "2027/1", Instant.now());
        Assessment assessment = new Assessment(classroom, "Prova 1", null, layoutSpec.layoutVersion(), Instant.now());

        for (int n = 1; n <= layoutSpec.questionCount(); n++) {
            Question q = new Question(assessment, n);
            q.setStatement("Enunciado " + n);
            q.setCorrectOption("A");
            for (String letter : layoutSpec.options()) {
                Option opt = new Option(q, letter);
                opt.applySeedApproved("Texto " + letter, "Justificativa " + letter);
                q.addOption(opt);
            }
            assessment.addQuestion(q);
        }

        assertThat(validator.findMissingItems(assessment.getQuestions())).isEmpty();

        // Editar à mão a alternativa B da questão 3 deixa a justificativa pendente de aprovação
        Question q3 = assessment.getQuestions().get(2);
        q3.getOptions().get(1).applyManualEdit("Texto B", "Justificativa editada manualmente", false);

        // Limpar enunciado da questão 5
        Question q5 = assessment.getQuestions().get(4);
        q5.setStatement("   ");

        assertThat(validator.findMissingItems(assessment.getQuestions()))
                .containsExactly(
                        "Questão 3: justificativa pendente de aprovação nas alternativas B.",
                        "Questão 5: enunciado não preenchido.");
    }
}
