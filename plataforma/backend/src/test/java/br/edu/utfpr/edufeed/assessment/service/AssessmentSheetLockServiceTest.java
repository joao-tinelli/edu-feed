package br.edu.utfpr.edufeed.assessment.service;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import br.edu.utfpr.edufeed.assessment.domain.Assessment;
import br.edu.utfpr.edufeed.assessment.domain.AssessmentStatus;
import br.edu.utfpr.edufeed.assessment.domain.Option;
import br.edu.utfpr.edufeed.assessment.domain.Question;
import br.edu.utfpr.edufeed.assessment.repository.AssessmentRepository;
import br.edu.utfpr.edufeed.assessment.repository.QuestionRepository;
import br.edu.utfpr.edufeed.assessment.web.AssessmentDetailDto;
import br.edu.utfpr.edufeed.assessment.web.UpdateAssessmentRequest;
import br.edu.utfpr.edufeed.assessment.web.UpdateOptionInput;
import br.edu.utfpr.edufeed.assessment.web.UpdateQuestionInput;
import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.domain.Role;
import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import br.edu.utfpr.edufeed.classroom.repository.ClassroomRepository;
import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import br.edu.utfpr.edufeed.common.web.ApiException;
import br.edu.utfpr.edufeed.vlm.service.PromptTemplateService;
import br.edu.utfpr.edufeed.vlm.service.SimulatedVlmProvider;
import br.edu.utfpr.edufeed.vlm.service.VlmCallRecorder;
import br.edu.utfpr.edufeed.vlm.service.VlmCostCalculator;
import br.edu.utfpr.edufeed.vlm.service.VlmJsonValidator;
import br.edu.utfpr.edufeed.vlm.service.VlmProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssessmentSheetLockServiceTest {

    @Mock
    private AssessmentRepository assessmentRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private ClassroomRepository classroomRepository;

    @Mock
    private AssessmentSheetPort sheetPort;

    @Mock
    private VlmCallRecorder vlmCallRecorder;

    private LayoutSpec layoutSpec;
    private AssessmentService assessmentService;

    @BeforeEach
    void setUp() throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        layoutSpec = new LayoutSpec.LayoutSpecConfig().layoutSpec(mapper);
        assessmentService = new AssessmentService(
                assessmentRepository,
                questionRepository,
                classroomRepository,
                layoutSpec,
                new AssessmentCompletenessValidator(layoutSpec),
                sheetPort,
                new PromptTemplateService(),
                new VlmJsonValidator(mapper),
                new SimulatedVlmProvider(mapper),
                vlmCallRecorder,
                new VlmCostCalculator(new VlmProperties()),
                Clock.fixed(Instant.parse("2026-12-16T12:00:00Z"), ZoneOffset.UTC),
                "gemma-4-31b-it");
    }

    @Test
    void readyAssessmentCannotReturnToDraftOrBeEditedWhenSheetsExist() {
        Assessment ready = buildReadyAssessment();
        when(assessmentRepository.findByIdAndTeacherIdForUpdate(10L, 1L)).thenReturn(Optional.of(ready));
        when(sheetPort.countByAssessmentId(10L)).thenReturn(3L);

        assertThatThrownBy(() -> assessmentService.reopenDraft(1L, 10L))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getCode())
                .isEqualTo("ASSESSMENT_HAS_SHEETS");

        UpdateAssessmentRequest updateRequest = buildValidUpdateRequest("Novo título");
        assertThatThrownBy(() -> assessmentService.updateAssessment(1L, 10L, updateRequest))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getCode())
                .isEqualTo("ASSESSMENT_HAS_SHEETS");
    }

    @Test
    void readyAssessmentWithoutSheetsCanReturnToDraftOrAutoRevertOnUnapprovedEdit() {
        Assessment ready = buildReadyAssessment();
        when(assessmentRepository.findByIdAndTeacherIdForUpdate(10L, 1L)).thenReturn(Optional.of(ready));
        when(questionRepository.findAllByAssessmentIdWithOptions(10L)).thenReturn(ready.getQuestions());
        when(sheetPort.countByAssessmentId(10L)).thenReturn(0L);

        UpdateAssessmentRequest editJustificationRequest = buildValidUpdateRequest("Prova editada");
        AssessmentDetailDto afterEdit = assessmentService.updateAssessment(1L, 10L, editJustificationRequest);

        assertThat(afterEdit.status()).isEqualTo(AssessmentStatus.DRAFT);
        assertThat(afterEdit.canMarkReady()).isFalse();
    }

    private Assessment buildReadyAssessment() {
        AppUser teacher = new AppUser("t@utfpr.edu.br", "hash", "Prof", Role.TEACHER, Instant.now());
        Classroom classroom = new Classroom(teacher, "AED", "2027/1", Instant.now());
        Assessment assessment = new Assessment(classroom, "Prova", null, layoutSpec.layoutVersion(), Instant.now());
        for (int n = 1; n <= layoutSpec.questionCount(); n++) {
            Question q = new Question(assessment, n);
            q.setStatement("Enunciado " + n);
            q.setCorrectOption("A");
            for (String letter : layoutSpec.options()) {
                Option opt = new Option(q, letter);
                opt.applySeedApproved("Alternativa " + letter, "Justificativa original " + letter);
                q.addOption(opt);
            }
            assessment.addQuestion(q);
        }
        assessment.setStatus(AssessmentStatus.READY);
        return assessment;
    }

    private UpdateAssessmentRequest buildValidUpdateRequest(String title) {
        List<UpdateQuestionInput> questions = java.util.stream.IntStream.rangeClosed(1, layoutSpec.questionCount())
                .mapToObj(n -> new UpdateQuestionInput(
                        n,
                        "Enunciado " + n,
                        "A",
                        layoutSpec.options().stream()
                                .map(l -> new UpdateOptionInput(l, "Alternativa " + l, "Justificativa alterada " + l))
                                .toList()))
                .toList();
        return new UpdateAssessmentRequest(title, null, questions);
    }
}
