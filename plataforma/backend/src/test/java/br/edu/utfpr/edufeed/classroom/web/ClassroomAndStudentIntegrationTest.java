package br.edu.utfpr.edufeed.classroom.web;

import java.nio.charset.StandardCharsets;

import br.edu.utfpr.edufeed.IntegrationTestBase;
import br.edu.utfpr.edufeed.auth.service.LoginAttemptService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ClassroomAndStudentIntegrationTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LoginAttemptService loginAttemptService;

    @BeforeEach
    void clearLocks() {
        loginAttemptService.clearAll();
    }

    @Test
    void ca11_1_teacherCannotSeeOrModifyClassroomsAndStudentsOfAnotherTeacher() throws Exception {
        String tokenA = registerAndLoginTeacher("prof.a.11@utfpr.edu.br");
        String tokenB = registerAndLoginTeacher("prof.b.11@utfpr.edu.br");
        String adminToken = loginToken("admin@edufeed.test", "test-only-placeholder");

        long classroomA = createClassroom(tokenA, "Estrutura de Dados", "2027/1");
        long studentA = createStudent(tokenA, classroomA, "Gabriel Martins", "1100110");

        // Professor B não lista a turma de A e recebe 404 em todas as rotas de detalhe/edição/exclusão
        mockMvc.perform(get("/api/classrooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==%d)]".formatted(classroomA)).isEmpty());

        mockMvc.perform(get("/api/classrooms/" + classroomA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CLASSROOM_NOT_FOUND"));

        mockMvc.perform(put("/api/classrooms/" + classroomA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Invadida\",\"term\":\"2027/2\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/classrooms/" + classroomA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/classrooms/" + classroomA + "/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/students/" + studentA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Outro\",\"ra\":\"1100110\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));

        mockMvc.perform(post("/api/students/" + studentA + "/invite")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/students/" + studentA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Admin também recebe 403 nos endpoints exclusivos de professor
        mockMvc.perform(post("/api/classrooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Turma\",\"term\":\"2027/1\"}"))
                .andExpect(status().isForbidden());

        // Professor A edita e exclui os próprios registros normalmente
        mockMvc.perform(put("/api/classrooms/" + classroomA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Estrutura de Dados 1\",\"term\":\"2027/1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Estrutura de Dados 1"))
                .andExpect(jsonPath("$.studentCount").value(1));

        mockMvc.perform(delete("/api/students/" + studentA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/classrooms/" + classroomA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isNoContent());
    }

    @Test
    void ca11_2_invalidRaRejectedWithPortugueseMessageAndDuplicateRaReturns409() throws Exception {
        String token = registerAndLoginTeacher("prof.ra.11@utfpr.edu.br");
        long classroomId = createClassroom(token, "Compiladores", "2027/1");

        for (String invalidRa : new String[] {"123456", "12345678", "12345AB"}) {
            mockMvc.perform(post("/api/classrooms/" + classroomId + "/students")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Aluno Teste\",\"ra\":\"%s\"}".formatted(invalidRa)))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.errors.ra").value("O RA deve conter exatamente 7 dígitos numéricos."));
        }

        createStudent(token, classroomId, "Larissa Gomes", "4455667");

        mockMvc.perform(post("/api/classrooms/" + classroomId + "/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Outro Nome\",\"ra\":\"4455667\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RA_ALREADY_EXISTS"));
    }

    @Test
    void ca11_3_csvImportSaves3ValidRowsReports1InvalidRowAndRejectsWholeInvalidFile() throws Exception {
        String token = registerAndLoginTeacher("prof.csv.11@utfpr.edu.br");
        long classroomId = createClassroom(token, "Banco de Dados", "2027/1");

        String csvContent = String.join("\n",
                "nome;ra",
                "Alice Moura;1063269",
                "Breno Farias;9020139",
                "Linha Ruim;ABC123",
                "Camila Rocha;0281266");

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "alunos.csv",
                "text/csv",
                csvContent.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/classrooms/" + classroomId + "/students/import")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acceptedCount").value(3))
                .andExpect(jsonPath("$.rejectedCount").value(1))
                .andExpect(jsonPath("$.rejected[0].lineNumber").value(4))
                .andExpect(jsonPath("$.rejected[0].reason")
                        .value("O RA deve conter exatamente 7 dígitos numéricos."));

        mockMvc.perform(get("/api/classrooms/" + classroomId + "/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        // Arquivo inteiro inválido não grava nada
        MockMultipartFile badFile = new MockMultipartFile(
                "file",
                "invalido.csv",
                "text/csv",
                "nome;ra\nErro1;12\nErro2;letras".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/classrooms/" + classroomId + "/students/import")
                        .file(badFile)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CSV_ALL_ROWS"));

        mockMvc.perform(get("/api/classrooms/" + classroomId + "/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void ca11_4_and_ca11_5_regeneratingInviteInvalidatesFirstCodeAndRegistrationMarksStudentLinked() throws Exception {
        String token = registerAndLoginTeacher("prof.convite.11@utfpr.edu.br");
        long classroomId = createClassroom(token, "Redes de Computadores", "2027/1");
        long studentId = createStudent(token, classroomId, "Eduardo Nunes", "7788990");

        // Situação inicial: NO_INVITE
        mockMvc.perform(get("/api/classrooms/" + classroomId + "/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accountStatus").value("NO_INVITE"));

        // 1º convite gerado -> INVITE_PENDING
        MvcResult firstInviteRes = mockMvc.perform(post("/api/students/" + studentId + "/invite")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isCreated())
                .andReturn();
        String firstCode = objectMapper.readTree(firstInviteRes.getResponse().getContentAsString())
                .get("code").asText();

        // 2º convite gerado -> invalida o primeiro (CA-11.4)
        MvcResult secondInviteRes = mockMvc.perform(post("/api/students/" + studentId + "/invite")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isCreated())
                .andReturn();
        String secondCode = objectMapper.readTree(secondInviteRes.getResponse().getContentAsString())
                .get("code").asText();
        assertThat(secondCode).isNotEqualTo(firstCode);

        mockMvc.perform(get("/api/auth/invites/" + firstCode))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.code").value("INVITE_EXPIRED"));

        mockMvc.perform(get("/api/classrooms/" + classroomId + "/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accountStatus").value("INVITE_PENDING"))
                .andExpect(jsonPath("$[0].pendingInviteCode").value(secondCode));

        // Aluno usa o segundo convite -> situação na tabela passa a LINKED (CA-11.5)
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "Eduardo Nunes",
                                  "email": "eduardo.nunes@alunos.utfpr.edu.br",
                                  "password": "Senha123valida"
                                }
                                """.formatted(secondCode)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/classrooms/" + classroomId + "/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accountStatus").value("LINKED"))
                .andExpect(jsonPath("$[0].pendingInviteCode").isEmpty());

        // Aluno já vinculado não recebe novo convite
        mockMvc.perform(post("/api/students/" + studentId + "/invite")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STUDENT_ALREADY_LINKED"));
    }

    private String registerAndLoginTeacher(String email) throws Exception {
        String adminToken = loginToken("admin@edufeed.test", "test-only-placeholder");
        MvcResult inv = mockMvc.perform(post("/api/admin/invites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isCreated())
                .andReturn();
        String code = objectMapper.readTree(inv.getResponse().getContentAsString()).get("code").asText();

        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "Docente %s",
                                  "email": "%s",
                                  "password": "Senha123valida"
                                }
                                """.formatted(code, email, email)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(reg.getResponse().getContentAsString()).get("token").asText();
    }

    private String loginToken(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    private long createClassroom(String token, String name, String term) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/classrooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"term\":\"%s\"}".formatted(name, term)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    private long createStudent(String token, long classroomId, String name, String ra) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/classrooms/" + classroomId + "/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"ra\":\"%s\"}".formatted(name, ra)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}
