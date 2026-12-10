package br.edu.utfpr.edufeed.classroom.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;

import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.domain.Role;
import br.edu.utfpr.edufeed.auth.repository.AppUserRepository;
import br.edu.utfpr.edufeed.auth.repository.InviteRepository;
import br.edu.utfpr.edufeed.auth.service.InviteCodeGenerator;
import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import br.edu.utfpr.edufeed.classroom.domain.Student;
import br.edu.utfpr.edufeed.classroom.repository.ClassroomRepository;
import br.edu.utfpr.edufeed.classroom.repository.StudentRepository;
import br.edu.utfpr.edufeed.classroom.web.UpdateStudentRequest;
import br.edu.utfpr.edufeed.common.web.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClassroomServicePortsTest {

    private ClassroomRepository classroomRepo;
    private StudentRepository studentRepo;
    private InviteRepository inviteRepo;
    private ClassroomAssessmentPort assessmentPort;
    private StudentSheetAssociationPort sheetPort;
    private ClassroomService service;
    private Instant now;

    @BeforeEach
    void init() {
        classroomRepo = Mockito.mock(ClassroomRepository.class);
        studentRepo = Mockito.mock(StudentRepository.class);
        AppUserRepository userRepo = Mockito.mock(AppUserRepository.class);
        inviteRepo = Mockito.mock(InviteRepository.class);
        assessmentPort = Mockito.mock(ClassroomAssessmentPort.class);
        sheetPort = Mockito.mock(StudentSheetAssociationPort.class);
        now = Instant.parse("2026-12-10T12:00:00Z");
        service = new ClassroomService(
                classroomRepo,
                studentRepo,
                userRepo,
                inviteRepo,
                new InviteCodeGenerator(),
                new StudentCsvParser(),
                assessmentPort,
                sheetPort,
                Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void blocksDeletingClassroomWhenAssessmentsExist() {
        AppUser teacher = new AppUser("docente@utfpr.edu.br", "hash", "Docente", Role.TEACHER, now);
        Classroom classroom = new Classroom(teacher, "Algoritmos", "2027/1", now);
        ReflectionTestUtils.setField(classroom, "id", 10L);

        when(classroomRepo.findByIdAndTeacherId(10L, 1L)).thenReturn(Optional.of(classroom));
        when(assessmentPort.countByClassroomId(10L)).thenReturn(2L);

        assertThatThrownBy(() -> service.deleteClassroom(1L, 10L))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> {
                    ApiException ex = (ApiException) e;
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("CLASSROOM_HAS_ASSESSMENTS");
                });
    }

    @Test
    void editingRaWithAssociatedSheetsRequiresConfirmationAndTriggersReassignment() {
        AppUser teacher = new AppUser("docente@utfpr.edu.br", "hash", "Docente", Role.TEACHER, now);
        Classroom classroom = new Classroom(teacher, "Algoritmos", "2027/1", now);
        ReflectionTestUtils.setField(classroom, "id", 10L);
        Student student = new Student(classroom, "Helena", "1063269", now);
        ReflectionTestUtils.setField(student, "id", 55L);

        when(studentRepo.findByIdAndTeacherId(55L, 1L)).thenReturn(Optional.of(student));
        when(studentRepo.existsByRaAndIdNot("9020139", 55L)).thenReturn(false);
        when(sheetPort.countAssociatedSheets(55L)).thenReturn(3L);
        when(sheetPort.countAssociatedSheetsByStudentIds(anyCollection())).thenReturn(Map.of(55L, 3L));

        assertThatThrownBy(() -> service.updateStudent(
                1L, 55L, new UpdateStudentRequest("Helena", "9020139", false)))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).getCode())
                        .isEqualTo("RA_CHANGE_CONFIRMATION_REQUIRED"));

        var updated = service.updateStudent(
                1L, 55L, new UpdateStudentRequest("Helena Costa", "9020139", true));
        assertThat(updated.ra()).isEqualTo("9020139");
        assertThat(updated.name()).isEqualTo("Helena Costa");
        verify(sheetPort).reassignUnpublishedSheetsOnRaChange(eq(student), eq("1063269"), eq("9020139"));
    }
}
