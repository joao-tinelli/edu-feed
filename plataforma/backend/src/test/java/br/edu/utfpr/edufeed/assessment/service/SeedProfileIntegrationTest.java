package br.edu.utfpr.edufeed.assessment.service;

import java.util.List;
import java.util.stream.Collectors;

import br.edu.utfpr.edufeed.IntegrationTestBase;
import br.edu.utfpr.edufeed.assessment.domain.Assessment;
import br.edu.utfpr.edufeed.assessment.domain.AssessmentStatus;
import br.edu.utfpr.edufeed.assessment.domain.JustificationStatus;
import br.edu.utfpr.edufeed.assessment.domain.Option;
import br.edu.utfpr.edufeed.assessment.domain.Question;
import br.edu.utfpr.edufeed.assessment.repository.AssessmentRepository;
import br.edu.utfpr.edufeed.assessment.repository.QuestionRepository;
import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.repository.AppUserRepository;
import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import br.edu.utfpr.edufeed.classroom.repository.ClassroomRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles({"test", "seed"})
class SeedProfileIntegrationTest extends IntegrationTestBase {

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private ClassroomRepository classroomRepository;

    @Autowired
    private AssessmentRepository assessmentRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private AssessmentSeedService seedService;

    @Test
    void ca12_5_seedProfileCreatesFictionalAssessmentReadyWithExpectedAnswerKeyAnd50ApprovedJustifications() {
        AppUser seedTeacher = userRepository.findByEmail("professor.seed@edufeed.local").orElseThrow();
        List<Classroom> classrooms = classroomRepository.findAllByTeacherIdOrderByCreatedAtDescIdDesc(seedTeacher.getId());
        assertThat(classrooms).hasSize(1);

        List<Assessment> assessments = assessmentRepository.findAllByClassroomIdOrderByCreatedAtDescIdDesc(
                classrooms.getFirst().getId());
        assertThat(assessments).hasSize(1);

        Assessment seeded = assessments.getFirst();
        assertThat(seeded.getStatus()).isEqualTo(AssessmentStatus.READY);
        assertThat(seeded.getTitle()).isEqualTo("Avaliação fictícia — Algoritmos e Estruturas de Dados");

        List<Question> questions = questionRepository.findAllByAssessmentIdWithOptions(seeded.getId());
        assertThat(questions).hasSize(10);

        String answerKey = questions.stream()
                .map(Question::getCorrectOption)
                .collect(Collectors.joining(" "));
        assertThat(answerKey).isEqualTo("C E E A E E B D C A");

        List<Option> allOptions = questions.stream()
                .flatMap(q -> q.getOptions().stream())
                .toList();
        assertThat(allOptions).hasSize(50);
        assertThat(allOptions).allSatisfy(option -> {
            assertThat(option.getText()).isNotBlank();
            assertThat(option.getJustification()).isNotBlank();
            assertThat(option.getJustificationStatus()).isEqualTo(JustificationStatus.APPROVED);
        });

        // Idempotente: rodar o seed novamente não duplica a avaliação
        Assessment again = seedService.seedDefaultClassroomAndAssessment();
        assertThat(again.getId()).isEqualTo(seeded.getId());
        assertThat(assessmentRepository.countByClassroomId(classrooms.getFirst().getId())).isEqualTo(1L);
    }
}
