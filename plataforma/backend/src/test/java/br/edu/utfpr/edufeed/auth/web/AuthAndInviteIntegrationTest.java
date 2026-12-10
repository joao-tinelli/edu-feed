package br.edu.utfpr.edufeed.auth.web;

import java.time.Duration;
import java.time.Instant;

import br.edu.utfpr.edufeed.IntegrationTestBase;
import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.domain.Invite;
import br.edu.utfpr.edufeed.auth.domain.Role;
import br.edu.utfpr.edufeed.auth.repository.AppUserRepository;
import br.edu.utfpr.edufeed.auth.repository.InviteRepository;
import br.edu.utfpr.edufeed.auth.service.AdminBootstrap;
import br.edu.utfpr.edufeed.auth.service.InviteCodeGenerator;
import br.edu.utfpr.edufeed.auth.service.LoginAttemptService;
import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import br.edu.utfpr.edufeed.classroom.domain.Student;
import br.edu.utfpr.edufeed.classroom.repository.ClassroomRepository;
import br.edu.utfpr.edufeed.classroom.repository.StudentRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(OutputCaptureExtension.class)
class AuthAndInviteIntegrationTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private InviteRepository inviteRepository;

    @Autowired
    private ClassroomRepository classroomRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AdminBootstrap adminBootstrap;

    @Autowired
    private InviteCodeGenerator codeGenerator;

    @Autowired
    private LoginAttemptService loginAttemptService;

    @BeforeEach
    void resetLoginAttempts() {
        loginAttemptService.clearAll();
    }

    @Test
    void ca10_1_initialAdminCreatedOnceAndRestartDoesNotCreateAnother() throws Exception {
        assertThat(userRepository.countByRole(Role.ADMIN)).isEqualTo(1);

        // Simula reinicialização chamando o bootstrap novamente
        adminBootstrap.ensureInitialAdmin();
        assertThat(userRepository.countByRole(Role.ADMIN)).isEqualTo(1);

        String adminToken = loginAndGetToken("admin@edufeed.test", "test-only-placeholder");
        mockMvc.perform(get("/api/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@edufeed.test"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void ca10_2_adminGeneratesTeacherInviteUsedOnceAndSecondUseReturns409InPortuguese() throws Exception {
        String adminToken = loginAndGetToken("admin@edufeed.test", "test-only-placeholder");

        MvcResult inviteResult = mockMvc.perform(post("/api/admin/invites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("TEACHER"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        JsonNode createdInvite = objectMapper.readTree(inviteResult.getResponse().getContentAsString());
        String code = createdInvite.get("code").asText();
        assertThat(code).matches("^[2-9A-HJ-KM-NP-Z]{12}$");

        mockMvc.perform(get("/api/auth/invites/" + code.toLowerCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.role").value("TEACHER"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "Prof. Carlos Andrade",
                                  "email": "carlos.andrade@utfpr.edu.br",
                                  "password": "Senha123valida"
                                }
                                """.formatted(code)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("TEACHER"))
                .andExpect(jsonPath("$.user.email").value("carlos.andrade@utfpr.edu.br"));

        // Lista do admin passa a exibir o convite como USED
        mockMvc.perform(get("/api/admin/invites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code=='%s')].status".formatted(code)).value("USED"));

        // Segundo uso do mesmo código retorna 409 com ProblemDetail em português
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "Outro Docente",
                                  "email": "outro.docente@utfpr.edu.br",
                                  "password": "Senha123valida"
                                }
                                """.formatted(code)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVITE_ALREADY_USED"))
                .andExpect(jsonPath("$.detail").value("Este código de convite já foi utilizado."));
    }

    @Test
    void ca10_3_expiredInviteReturns410AndDoesNotCreateAccount() throws Exception {
        AppUser admin = userRepository.findByEmail("admin@edufeed.test").orElseThrow();
        Instant past = Instant.now().minus(Duration.ofHours(2));
        String code = codeGenerator.generateUniqueCode(inviteRepository::existsByCode);
        inviteRepository.save(Invite.forTeacher(code, admin, past, past.minus(Duration.ofDays(30))));

        mockMvc.perform(get("/api/auth/invites/" + code))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.code").value("INVITE_EXPIRED"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "Docente Expirado",
                                  "email": "expirado@utfpr.edu.br",
                                  "password": "Senha123valida"
                                }
                                """.formatted(code)))
                .andExpect(status().isGone())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVITE_EXPIRED"));

        assertThat(userRepository.findByEmail("expirado@utfpr.edu.br")).isEmpty();
    }

    @Test
    void ca10_4_studentRegisteredByInviteIsLinkedToStudentAndMeShowsNameAndClassroomWithoutRaEndpoint() throws Exception {
        AppUser teacher = registerTeacherViaInvite("docente.turma@utfpr.edu.br", "Senha123valida");
        Instant now = Instant.now();
        Classroom classroom = classroomRepository.save(
                new Classroom(teacher, "Algoritmos e Estruturas de Dados", "2027/1", now));
        Student student = studentRepository.save(
                new Student(classroom, "Ana Clara Ribeiro", "2345678", now));
        String code = codeGenerator.generateUniqueCode(inviteRepository::existsByCode);
        inviteRepository.save(Invite.forStudent(code, teacher, student, now.plus(Duration.ofDays(30)), now));

        // Validação pública do código exibe papel, nome e turma do aluno
        mockMvc.perform(get("/api/auth/invites/" + code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.studentName").value("Ana Clara Ribeiro"))
                .andExpect(jsonPath("$.classroomName").value("Algoritmos e Estruturas de Dados"))
                .andExpect(jsonPath("$.classroomTerm").value("2027/1"));

        // Mesmo que o cliente envie um campo extra "ra", ele é ignorado e o RA oficial permanece intacto
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "Ana Clara Ribeiro",
                                  "email": "anaclara@alunos.utfpr.edu.br",
                                  "password": "Senha123valida",
                                  "ra": "9999999"
                                }
                                """.formatted(code)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andReturn();

        String studentToken = objectMapper.readTree(regResult.getResponse().getContentAsString())
                .get("token").asText();

        mockMvc.perform(get("/api/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ana Clara Ribeiro"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.student.studentName").value("Ana Clara Ribeiro"))
                .andExpect(jsonPath("$.student.ra").value("2345678"))
                .andExpect(jsonPath("$.student.classroomName").value("Algoritmos e Estruturas de Dados"))
                .andExpect(jsonPath("$.student.classroomTerm").value("2027/1"));

        // Não existe endpoint em /api/me para o aluno alterar dados ou RA
        mockMvc.perform(put("/api/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ra\":\"9999999\"}"))
                .andExpect(status().isMethodNotAllowed());

        mockMvc.perform(patch("/api/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ra\":\"9999999\"}"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void ca10_5_roleEndpointsReturn403ForUnauthorizedRoles() throws Exception {
        String adminToken = loginAndGetToken("admin@edufeed.test", "test-only-placeholder");
        registerTeacherViaInvite("prof.perm@utfpr.edu.br", "Senha123valida");
        String teacherToken = loginAndGetToken("prof.perm@utfpr.edu.br", "Senha123valida");

        AppUser teacher = userRepository.findByEmail("prof.perm@utfpr.edu.br").orElseThrow();
        Instant now = Instant.now();
        Classroom classroom = classroomRepository.save(new Classroom(teacher, "Programação Web", "2027/1", now));
        Student student = studentRepository.save(new Student(classroom, "Bruno Lima", "3456789", now));
        String studentInviteCode = codeGenerator.generateUniqueCode(inviteRepository::existsByCode);
        inviteRepository.save(Invite.forStudent(
                studentInviteCode, teacher, student, now.plus(Duration.ofDays(30)), now));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "Bruno Lima",
                                  "email": "bruno.lima@alunos.utfpr.edu.br",
                                  "password": "Senha123valida"
                                }
                                """.formatted(studentInviteCode)))
                .andExpect(status().isCreated());
        String studentToken = loginAndGetToken("bruno.lima@alunos.utfpr.edu.br", "Senha123valida");

        // Endpoints de admin retornam 403 para professor e aluno
        mockMvc.perform(get("/api/admin/invites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/admin/invites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/invites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Endpoints de professor retornam 403 para aluno e para admin
        mockMvc.perform(get("/api/classrooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/classrooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // Endpoints de aluno retornam 403 para professor
        mockMvc.perform(get("/api/student/results")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void ca10_6_passwordsStoredWithBcryptAndLogsDoNotContainPasswordOrToken(CapturedOutput output) throws Exception {
        String rawPassword = "SegredoUnico987654";
        registerTeacherViaInvite("seguranca.log@utfpr.edu.br", rawPassword);
        String jwtToken = loginAndGetToken("seguranca.log@utfpr.edu.br", rawPassword);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "seguranca.log@utfpr.edu.br",
                                  "password": "TentativaErrada554433"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha incorretos."));

        AppUser stored = userRepository.findByEmail("seguranca.log@utfpr.edu.br").orElseThrow();
        assertThat(stored.getPasswordHash())
                .startsWith("$2a$")
                .isNotEqualTo(rawPassword);

        String logs = output.getAll();
        assertThat(logs).doesNotContain(rawPassword);
        assertThat(logs).doesNotContain("TentativaErrada554433");
        assertThat(logs).doesNotContain("test-only-placeholder");
        assertThat(logs).doesNotContain(jwtToken);
    }

    @Test
    void ca10_7_fiveWrongPasswordsLockLoginForEmailAndInactiveUserCannotAuthenticate() throws Exception {
        registerTeacherViaInvite("bloqueio@utfpr.edu.br", "Senha123correta");

        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "email": "bloqueio@utfpr.edu.br",
                                      "password": "SenhaErrada%d"
                                    }
                                    """.formatted(i)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                    .andExpect(jsonPath("$.detail").value("E-mail ou senha incorretos."));
        }

        // 6ª tentativa — mesmo com a senha correta — está bloqueada por 5 minutos
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "BLOQUEIO@utfpr.edu.br",
                                  "password": "Senha123correta"
                                }
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("LOGIN_LOCKED"));

        // Usuário inativo não autentica nem por login nem por token já emitido
        registerTeacherViaInvite("inativo@utfpr.edu.br", "Senha123correta");
        String existingToken = loginAndGetToken("inativo@utfpr.edu.br", "Senha123correta");
        AppUser inactive = userRepository.findByEmail("inativo@utfpr.edu.br").orElseThrow();
        inactive.setActive(false);
        userRepository.save(inactive);

        mockMvc.perform(get("/api/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + existingToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "inativo@utfpr.edu.br",
                                  "password": "Senha123correta"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    private AppUser registerTeacherViaInvite(String email, String password) throws Exception {
        String adminToken = loginAndGetToken("admin@edufeed.test", "test-only-placeholder");
        MvcResult inviteRes = mockMvc.perform(post("/api/admin/invites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isCreated())
                .andReturn();
        String code = objectMapper.readTree(inviteRes.getResponse().getContentAsString()).get("code").asText();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "Docente %s",
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(code, email, email, password)))
                .andExpect(status().isCreated());

        return userRepository.findByEmail(email).orElseThrow();
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }
}
