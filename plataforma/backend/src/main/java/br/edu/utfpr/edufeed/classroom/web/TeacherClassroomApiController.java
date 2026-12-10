package br.edu.utfpr.edufeed.classroom.web;

import java.io.IOException;
import java.util.List;

import br.edu.utfpr.edufeed.auth.service.AuthenticatedUser;
import br.edu.utfpr.edufeed.classroom.service.ClassroomService;
import br.edu.utfpr.edufeed.common.web.ApiException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class TeacherClassroomApiController {

    private final ClassroomService classroomService;

    public TeacherClassroomApiController(ClassroomService classroomService) {
        this.classroomService = classroomService;
    }

    @GetMapping("/classrooms")
    public List<ClassroomDto> listClassrooms(@AuthenticationPrincipal AuthenticatedUser teacher) {
        return classroomService.listClassrooms(teacher.id());
    }

    @PostMapping("/classrooms")
    public ResponseEntity<ClassroomDto> createClassroom(
            @AuthenticationPrincipal AuthenticatedUser teacher,
            @Valid @RequestBody ClassroomRequest body) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(classroomService.createClassroom(teacher.id(), body));
    }

    @GetMapping("/classrooms/{id}")
    public ClassroomDto getClassroom(
            @AuthenticationPrincipal AuthenticatedUser teacher,
            @PathVariable Long id) {
        return classroomService.getClassroom(teacher.id(), id);
    }

    @PutMapping("/classrooms/{id}")
    public ClassroomDto updateClassroom(
            @AuthenticationPrincipal AuthenticatedUser teacher,
            @PathVariable Long id,
            @Valid @RequestBody ClassroomRequest body) {
        return classroomService.updateClassroom(teacher.id(), id, body);
    }

    @DeleteMapping("/classrooms/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteClassroom(
            @AuthenticationPrincipal AuthenticatedUser teacher,
            @PathVariable Long id) {
        classroomService.deleteClassroom(teacher.id(), id);
    }

    @GetMapping("/classrooms/{id}/students")
    public List<StudentDto> listStudents(
            @AuthenticationPrincipal AuthenticatedUser teacher,
            @PathVariable Long id) {
        return classroomService.listStudents(teacher.id(), id);
    }

    @PostMapping("/classrooms/{id}/students")
    public ResponseEntity<StudentDto> createStudent(
            @AuthenticationPrincipal AuthenticatedUser teacher,
            @PathVariable Long id,
            @Valid @RequestBody CreateStudentRequest body) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(classroomService.createStudent(teacher.id(), id, body));
    }

    @PostMapping(value = "/classrooms/{id}/students/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CsvImportResultDto importStudentsCsv(
            @AuthenticationPrincipal AuthenticatedUser teacher,
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        try {
            return classroomService.importStudentsCsv(teacher.id(), id, file.getBytes());
        } catch (IOException ex) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_CSV_FILE",
                    "Falha ao ler arquivo",
                    "Não foi possível ler o conteúdo do arquivo CSV enviado.");
        }
    }

    @PutMapping("/students/{id}")
    public StudentDto updateStudent(
            @AuthenticationPrincipal AuthenticatedUser teacher,
            @PathVariable Long id,
            @Valid @RequestBody UpdateStudentRequest body) {
        return classroomService.updateStudent(teacher.id(), id, body);
    }

    @DeleteMapping("/students/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStudent(
            @AuthenticationPrincipal AuthenticatedUser teacher,
            @PathVariable Long id) {
        classroomService.deleteStudent(teacher.id(), id);
    }

    @PostMapping("/students/{id}/invite")
    public ResponseEntity<StudentInviteDto> generateStudentInvite(
            @AuthenticationPrincipal AuthenticatedUser teacher,
            @PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(classroomService.generateStudentInvite(teacher.id(), id));
    }
}
