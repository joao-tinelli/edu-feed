package br.edu.utfpr.edufeed.classroom.service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.domain.Invite;
import br.edu.utfpr.edufeed.auth.domain.Role;
import br.edu.utfpr.edufeed.auth.repository.AppUserRepository;
import br.edu.utfpr.edufeed.auth.repository.InviteRepository;
import br.edu.utfpr.edufeed.auth.service.InviteCodeGenerator;
import br.edu.utfpr.edufeed.auth.service.InviteService;
import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import br.edu.utfpr.edufeed.classroom.domain.Student;
import br.edu.utfpr.edufeed.classroom.domain.StudentAccountStatus;
import br.edu.utfpr.edufeed.classroom.repository.ClassroomRepository;
import br.edu.utfpr.edufeed.classroom.repository.StudentRepository;
import br.edu.utfpr.edufeed.classroom.web.ClassroomDto;
import br.edu.utfpr.edufeed.classroom.web.ClassroomRequest;
import br.edu.utfpr.edufeed.classroom.web.CreateStudentRequest;
import br.edu.utfpr.edufeed.classroom.web.CsvImportResultDto;
import br.edu.utfpr.edufeed.classroom.web.CsvRejectedLineDto;
import br.edu.utfpr.edufeed.classroom.web.StudentDto;
import br.edu.utfpr.edufeed.classroom.web.StudentInviteDto;
import br.edu.utfpr.edufeed.classroom.web.UpdateStudentRequest;
import br.edu.utfpr.edufeed.common.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClassroomService {

    private final ClassroomRepository classroomRepository;
    private final StudentRepository studentRepository;
    private final AppUserRepository userRepository;
    private final InviteRepository inviteRepository;
    private final InviteCodeGenerator inviteCodeGenerator;
    private final StudentCsvParser csvParser;
    private final ClassroomAssessmentPort assessmentPort;
    private final StudentSheetAssociationPort sheetAssociationPort;
    private final Clock clock;

    public ClassroomService(
            ClassroomRepository classroomRepository,
            StudentRepository studentRepository,
            AppUserRepository userRepository,
            InviteRepository inviteRepository,
            InviteCodeGenerator inviteCodeGenerator,
            StudentCsvParser csvParser,
            ClassroomAssessmentPort assessmentPort,
            StudentSheetAssociationPort sheetAssociationPort,
            Clock clock) {
        this.classroomRepository = classroomRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.inviteRepository = inviteRepository;
        this.inviteCodeGenerator = inviteCodeGenerator;
        this.csvParser = csvParser;
        this.assessmentPort = assessmentPort;
        this.sheetAssociationPort = sheetAssociationPort;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ClassroomDto> listClassrooms(Long teacherId) {
        List<Classroom> classrooms = classroomRepository.findAllByTeacherIdOrderByCreatedAtDescIdDesc(teacherId);
        if (classrooms.isEmpty()) {
            return List.of();
        }
        List<Long> ids = classrooms.stream().map(Classroom::getId).toList();
        Map<Long, Long> studentCounts = studentRepository.countByClassroomIds(ids).stream()
                .collect(Collectors.toMap(
                        StudentRepository.ClassroomStudentCount::getClassroomId,
                        StudentRepository.ClassroomStudentCount::getTotal));
        Map<Long, Long> assessmentCounts = assessmentPort.countByClassroomIds(ids);

        return classrooms.stream()
                .map(c -> new ClassroomDto(
                        c.getId(),
                        c.getName(),
                        c.getTerm(),
                        studentCounts.getOrDefault(c.getId(), 0L),
                        assessmentCounts.getOrDefault(c.getId(), 0L),
                        c.getCreatedAt()))
                .toList();
    }

    @Transactional
    public ClassroomDto createClassroom(Long teacherId, ClassroomRequest request) {
        AppUser teacher = loadActiveTeacher(teacherId);
        String name = request.name().trim();
        String term = request.term().trim();

        if (classroomRepository.existsByTeacherIdAndNameIgnoreCaseAndTermIgnoreCase(teacherId, name, term)) {
            throw duplicateClassroom();
        }

        Classroom saved = classroomRepository.save(new Classroom(teacher, name, term, clock.instant()));
        return new ClassroomDto(saved.getId(), saved.getName(), saved.getTerm(), 0L, 0L, saved.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public ClassroomDto getClassroom(Long teacherId, Long classroomId) {
        Classroom classroom = loadOwnedClassroom(teacherId, classroomId);
        long studentCount = studentRepository.countByClassroomIds(List.of(classroomId)).stream()
                .findFirst()
                .map(StudentRepository.ClassroomStudentCount::getTotal)
                .orElse(0L);
        long assessmentCount = assessmentPort.countByClassroomId(classroomId);
        return new ClassroomDto(
                classroom.getId(),
                classroom.getName(),
                classroom.getTerm(),
                studentCount,
                assessmentCount,
                classroom.getCreatedAt());
    }

    @Transactional
    public ClassroomDto updateClassroom(Long teacherId, Long classroomId, ClassroomRequest request) {
        Classroom classroom = loadOwnedClassroom(teacherId, classroomId);
        String name = request.name().trim();
        String term = request.term().trim();

        if (classroomRepository.existsByTeacherIdAndNameIgnoreCaseAndTermIgnoreCaseAndIdNot(
                teacherId, name, term, classroomId)) {
            throw duplicateClassroom();
        }

        classroom.setName(name);
        classroom.setTerm(term);
        return getClassroom(teacherId, classroomId);
    }

    @Transactional
    public void deleteClassroom(Long teacherId, Long classroomId) {
        Classroom classroom = loadOwnedClassroom(teacherId, classroomId);
        if (assessmentPort.countByClassroomId(classroomId) > 0) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "CLASSROOM_HAS_ASSESSMENTS",
                    "Turma possui avaliações",
                    "Não é possível excluir uma turma que já possui avaliações cadastradas.");
        }
        classroomRepository.delete(classroom);
    }

    @Transactional(readOnly = true)
    public List<StudentDto> listStudents(Long teacherId, Long classroomId) {
        loadOwnedClassroom(teacherId, classroomId);
        List<Student> students = studentRepository.findAllByClassroomIdWithUserOrderByName(classroomId);
        return toStudentDtos(students);
    }

    @Transactional
    public StudentDto createStudent(Long teacherId, Long classroomId, CreateStudentRequest request) {
        Classroom classroom = loadOwnedClassroom(teacherId, classroomId);
        String name = request.name().trim();
        String ra = validateRaFormat(request.ra());

        if (studentRepository.existsByRa(ra)) {
            throw duplicateRa(ra);
        }

        Student saved = studentRepository.save(new Student(classroom, name, ra, clock.instant()));
        return new StudentDto(
                saved.getId(),
                classroom.getId(),
                saved.getName(),
                saved.getRa(),
                StudentAccountStatus.NO_INVITE,
                null,
                null,
                0L,
                saved.getCreatedAt());
    }

    @Transactional
    public CsvImportResultDto importStudentsCsv(Long teacherId, Long classroomId, byte[] csvBytes) {
        Classroom classroom = loadOwnedClassroom(teacherId, classroomId);
        StudentCsvParser.ParseResult parsed = csvParser.parse(csvBytes);

        List<CsvRejectedLineDto> rejected = new ArrayList<>(parsed.rejected());
        List<StudentCsvParser.CandidateRow> candidates = parsed.candidates();

        if (candidates.isEmpty()) {
            rejected.sort(Comparator.comparingInt(CsvRejectedLineDto::lineNumber));
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_CSV_ALL_ROWS",
                    "Nenhuma linha válida no CSV",
                    "Todas as linhas do arquivo CSV são inválidas; nenhum aluno foi gravado.");
        }

        Set<String> candidateRas = candidates.stream()
                .map(StudentCsvParser.CandidateRow::ra)
                .collect(Collectors.toSet());
        Set<String> existingRas = studentRepository.findExistingRas(candidateRas);

        Instant now = clock.instant();
        List<Student> toSave = new ArrayList<>();
        for (StudentCsvParser.CandidateRow row : candidates) {
            if (existingRas.contains(row.ra())) {
                rejected.add(new CsvRejectedLineDto(
                        row.lineNumber(),
                        row.rawLine(),
                        "Já existe um aluno cadastrado com o RA " + row.ra() + "."));
            } else {
                toSave.add(new Student(classroom, row.name(), row.ra(), now));
            }
        }

        rejected.sort(Comparator.comparingInt(CsvRejectedLineDto::lineNumber));
        List<Student> saved = toSave.isEmpty() ? List.of() : studentRepository.saveAll(toSave);
        List<StudentDto> importedDtos = saved.stream()
                .map(s -> new StudentDto(
                        s.getId(),
                        classroom.getId(),
                        s.getName(),
                        s.getRa(),
                        StudentAccountStatus.NO_INVITE,
                        null,
                        null,
                        0L,
                        s.getCreatedAt()))
                .toList();

        return new CsvImportResultDto(
                importedDtos.size(),
                rejected.size(),
                importedDtos,
                rejected);
    }

    @Transactional
    public StudentDto updateStudent(Long teacherId, Long studentId, UpdateStudentRequest request) {
        Student student = studentRepository.findByIdAndTeacherId(studentId, teacherId)
                .orElseThrow(ClassroomService::studentNotFound);

        String name = request.name().trim();
        String newRa = validateRaFormat(request.ra());
        String oldRa = student.getRa();

        if (!oldRa.equals(newRa)) {
            if (studentRepository.existsByRaAndIdNot(newRa, studentId)) {
                throw duplicateRa(newRa);
            }
            long associatedSheets = sheetAssociationPort.countAssociatedSheets(studentId);
            if (associatedSheets > 0 && !Boolean.TRUE.equals(request.confirmRaChange())) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "RA_CHANGE_CONFIRMATION_REQUIRED",
                        "Confirmação necessária",
                        "Este aluno possui folhas de respostas associadas. Confirme a alteração de RA para reassociar as folhas não publicadas.");
            }
            student.setRa(newRa);
            if (associatedSheets > 0) {
                sheetAssociationPort.reassignUnpublishedSheetsOnRaChange(student, oldRa, newRa);
            }
        }

        student.setName(name);
        return toStudentDtos(List.of(student)).getFirst();
    }

    @Transactional
    public void deleteStudent(Long teacherId, Long studentId) {
        Student student = studentRepository.findByIdAndTeacherId(studentId, teacherId)
                .orElseThrow(ClassroomService::studentNotFound);
        studentRepository.delete(student);
    }

    @Transactional
    public StudentInviteDto generateStudentInvite(Long teacherId, Long studentId) {
        AppUser teacher = loadActiveTeacher(teacherId);
        Student student = studentRepository.findByIdAndTeacherIdForUpdate(studentId, teacherId)
                .orElseThrow(ClassroomService::studentNotFound);

        if (student.getUser() != null) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "STUDENT_ALREADY_LINKED",
                    "Aluno já vinculado",
                    "Este aluno já ativou sua conta e não pode receber um novo convite.");
        }

        Instant now = clock.instant();
        for (Invite previous : inviteRepository.findUnusedUnrevokedByStudentId(studentId)) {
            previous.revoke(now);
        }

        String code = inviteCodeGenerator.generateUniqueCode(inviteRepository::existsByCode);
        Instant expiresAt = now.plus(InviteService.DEFAULT_VALIDITY);
        inviteRepository.save(Invite.forStudent(code, teacher, student, expiresAt, now));

        return new StudentInviteDto(student.getId(), student.getName(), student.getRa(), code, expiresAt);
    }

    private List<StudentDto> toStudentDtos(List<Student> students) {
        if (students.isEmpty()) {
            return List.of();
        }
        Instant now = clock.instant();
        List<Long> studentIds = students.stream().map(Student::getId).toList();
        Map<Long, Invite> pendingByStudent = new HashMap<>();
        for (Invite invite : inviteRepository.findActivePendingByStudentIds(studentIds, now)) {
            pendingByStudent.putIfAbsent(invite.getStudent().getId(), invite);
        }
        Map<Long, Long> sheetCounts = sheetAssociationPort.countAssociatedSheetsByStudentIds(studentIds);

        return students.stream()
                .map(s -> {
                    StudentAccountStatus status;
                    String pendingCode = null;
                    Instant pendingExpiresAt = null;
                    if (s.getUser() != null) {
                        status = StudentAccountStatus.LINKED;
                    } else if (pendingByStudent.containsKey(s.getId())) {
                        Invite pending = pendingByStudent.get(s.getId());
                        status = StudentAccountStatus.INVITE_PENDING;
                        pendingCode = pending.getCode();
                        pendingExpiresAt = pending.getExpiresAt();
                    } else {
                        status = StudentAccountStatus.NO_INVITE;
                    }
                    return new StudentDto(
                            s.getId(),
                            s.getClassroom().getId(),
                            s.getName(),
                            s.getRa(),
                            status,
                            pendingCode,
                            pendingExpiresAt,
                            sheetCounts.getOrDefault(s.getId(), 0L),
                            s.getCreatedAt());
                })
                .toList();
    }

    private Classroom loadOwnedClassroom(Long teacherId, Long classroomId) {
        return classroomRepository.findByIdAndTeacherId(classroomId, teacherId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "CLASSROOM_NOT_FOUND",
                        "Turma não encontrada",
                        "A turma solicitada não foi encontrada."));
    }

    private AppUser loadActiveTeacher(Long teacherId) {
        return userRepository.findById(teacherId)
                .filter(u -> u.isActive() && u.getRole() == Role.TEACHER)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.FORBIDDEN,
                        "FORBIDDEN",
                        "Acesso negado",
                        "Apenas professores ativos podem gerenciar turmas e alunos."));
    }

    private static String validateRaFormat(String rawRa) {
        String ra = rawRa == null ? "" : rawRa.trim();
        if (!StudentCsvParser.RA_PATTERN.matcher(ra).matches()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_RA_FORMAT",
                    "RA inválido",
                    "O RA deve conter exatamente 7 dígitos numéricos.");
        }
        return ra;
    }

    private static ApiException duplicateClassroom() {
        return new ApiException(
                HttpStatus.CONFLICT,
                "CLASSROOM_ALREADY_EXISTS",
                "Turma já cadastrada",
                "Você já possui uma turma cadastrada com este nome e período.");
    }

    private static ApiException duplicateRa(String ra) {
        return new ApiException(
                HttpStatus.CONFLICT,
                "RA_ALREADY_EXISTS",
                "RA já cadastrado",
                "Já existe um aluno cadastrado com o RA " + ra + ".");
    }

    private static ApiException studentNotFound() {
        return new ApiException(
                HttpStatus.NOT_FOUND,
                "STUDENT_NOT_FOUND",
                "Aluno não encontrado",
                "O aluno solicitado não foi encontrado.");
    }
}
