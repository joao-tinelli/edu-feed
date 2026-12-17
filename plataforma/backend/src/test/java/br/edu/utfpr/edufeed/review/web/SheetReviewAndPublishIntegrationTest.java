package br.edu.utfpr.edufeed.review.web;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import br.edu.utfpr.edufeed.IntegrationTestBase;
import br.edu.utfpr.edufeed.assessment.domain.Assessment;
import br.edu.utfpr.edufeed.assessment.service.AssessmentSeedService;
import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.repository.AppUserRepository;
import br.edu.utfpr.edufeed.auth.service.LoginAttemptService;
import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import br.edu.utfpr.edufeed.classroom.repository.ClassroomRepository;
import br.edu.utfpr.edufeed.classroom.repository.StudentRepository;
import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.reading.domain.Reading;
import br.edu.utfpr.edufeed.reading.repository.ReadingRepository;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus;
import br.edu.utfpr.edufeed.sheet.repository.AnswerSheetRepository;
import br.edu.utfpr.edufeed.sheet.service.SheetQueueWorker;
import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;
import br.edu.utfpr.edufeed.vlm.service.SimulatedVlmProvider;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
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

class SheetReviewAndPublishIntegrationTest extends IntegrationTestBase {

    // Gabarito oficial de avaliacao_ficticia_v1.json: C E E A E E B D C A
    private static final List<String> FICTIONAL_KEY = List.of(
            "C", "E", "E", "A", "E", "E", "B", "D", "C", "A");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LoginAttemptService loginAttemptService;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private ClassroomRepository classroomRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AssessmentSeedService assessmentSeedService;

    @Autowired
    private AnswerSheetRepository sheetRepository;

    @Autowired
    private ReadingRepository readingRepository;

    @Autowired
    private SimulatedVlmProvider simulatedVlmProvider;

    @Autowired
    private SheetQueueWorker queueWorker;

    @BeforeEach
    void setUp() {
        loginAttemptService.clearAll();
        simulatedVlmProvider.clearScriptedActions();
        sheetRepository.deleteAll();
    }

    @AfterEach
    void tearDown() {
        simulatedVlmProvider.clearScriptedActions();
        sheetRepository.deleteAll();
    }

    @Test
    void ca16_1_ca16_2_ca16_3_and_ca16_4_fullReviewAndPublishLifecycleEnforcesAllBusinessRules() throws Exception {
        String token = registerAndLoginTeacher("prof.ca16.1@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-16", "2027/1");
        ensureCleanRas(List.of("7160001", "7160002"));

        try {
            long student1Id = createStudentAndRegisterUser(
                    token, classroomId, "Igor Almeida", "7160001", "igor.ca16@alunos.utfpr.edu.br");
            createStudent(token, classroomId, "Júlia Rocha", "7160002");
            AppUser student1User = userRepository.findByEmail("igor.ca16@alunos.utfpr.edu.br").orElseThrow();

            Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
            Assessment assessment = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

            // Folha 1: RA inválido "12?4567" (sem aluno associado) e Q5 marcada B (errada; correta E) -> nota inicial 9
            List<String> marksWithQ5Wrong = List.of("C", "E", "E", "A", "B", "E", "B", "D", "C", "A");
            simulatedVlmProvider.enqueueRawOutputForPurpose(
                    VlmPurpose.READING,
                    buildReadingPayload("12?4567", marksWithQ5Wrong));
            byte[] img1Bytes = buildFakeValidPngBytes("ca16-sheet-1", 220);
            long sheet1Id = uploadPngBytes(token, assessment.getId(), "folha_igor.png", img1Bytes);
            queueWorker.drainAvailableQueue();

            // Folha 2: RA válido "7160002" -> AWAITING_REVIEW (ficará sem revisar para testar publicação parcial)
            simulatedVlmProvider.enqueueRawOutputForPurpose(
                    VlmPurpose.READING,
                    buildReadingPayload("7160002", FICTIONAL_KEY));
            long sheet2Id = uploadPngBytes(
                    token,
                    assessment.getId(),
                    "folha_julia.png",
                    buildFakeValidPngBytes("ca16-sheet-2", 220));
            queueWorker.drainAvailableQueue();

            // Fila ordenada por prioridade traz folha 1 (RA_INVALID) antes da folha 2, e permite filtro por flagType
            mockMvc.perform(get("/api/assessments/" + assessment.getId() + "/sheets")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].id").value(sheet1Id))
                    .andExpect(jsonPath("$[1].id").value(sheet2Id));

            mockMvc.perform(get("/api/assessments/" + assessment.getId() + "/sheets")
                            .param("flagType", "RA_INVALID")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(sheet1Id));

            // GET /api/sheets/{id}/image devolve exatamente os bytes da foto enviada
            MvcResult imgRes = mockMvc.perform(get("/api/sheets/" + sheet1Id + "/image")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.IMAGE_PNG))
                    .andReturn();
            assertThat(imgRes.getResponse().getContentAsByteArray()).isEqualTo(img1Bytes);

            // CA-16.1: publicar folha AWAITING_REVIEW é impossível pela API (409), tanto em lote quanto por ID direto
            mockMvc.perform(post("/api/assessments/" + assessment.getId() + "/publish")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("NO_REVIEWED_SHEETS_TO_PUBLISH"));

            mockMvc.perform(post("/api/assessments/" + assessment.getId() + "/publish")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"sheetIds\":[" + sheet1Id + "]}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("SHEET_NOT_REVIEWED"));

            // CA-16.2 (parte 1): folha sem aluno associado não pode ser marcada como revisada (409 com o que falta)
            mockMvc.perform(post("/api/sheets/" + sheet1Id + "/review")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("SHEET_REVIEW_INCOMPLETE"))
                    .andExpect(jsonPath("$.missingItems").isArray())
                    .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("aluno associado")));

            // CA-16.3: associa o aluno Igor e corrige a questão 5 de B para E (correta E):
            // nota sobe de 9 para 10, parágrafo 5 vira stale=true e a Reading original permanece com B
            mockMvc.perform(put("/api/sheets/" + sheet1Id + "/answers")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "studentId": %d,
                                      "answers": [
                                        { "questionNumber": 5, "mark": "E" }
                                      ]
                                    }
                                    """.formatted(student1Id)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.studentId").value(student1Id))
                    .andExpect(jsonPath("$.score").value(10))
                    .andExpect(jsonPath("$.questions[4].questionNumber").value(5))
                    .andExpect(jsonPath("$.questions[4].readingMark").value("B"))
                    .andExpect(jsonPath("$.questions[4].currentMark").value("E"))
                    .andExpect(jsonPath("$.questions[4].answerSource").value("TEACHER"))
                    .andExpect(jsonPath("$.questions[4].feedback.stale").value(true))
                    .andExpect(jsonPath("$.canMarkReviewed").value(false));

            List<Reading> readings = readingRepository.findAllByAnswerSheetIdWithAnswersOrderByLatest(sheet1Id);
            assertThat(readings).hasSize(1);
            assertThat(readings.getFirst().getAnswers().get(4).getMark()).isEqualTo(Mark.B);

            // CA-16.2 (parte 2): com parágrafo 5 desatualizado (stale=true), marcar como revisada falha com 409
            mockMvc.perform(post("/api/sheets/" + sheet1Id + "/review")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("SHEET_REVIEW_INCOMPLETE"))
                    .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Questão 5")));

            // Professor edita o parágrafo da Q4 e regenera os demais parágrafos (resolvendo stale da Q5 e mantendo Q4)
            mockMvc.perform(put("/api/sheets/" + sheet1Id + "/feedback/4")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"paragraph\":\"Parágrafo revisado pelo professor na questão 4.\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.questions[3].feedback.source").value("TEACHER"))
                    .andExpect(jsonPath("$.questions[3].feedback.stale").value(false));

            mockMvc.perform(post("/api/sheets/" + sheet1Id + "/feedback/regenerate")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.questions[3].feedback.source").value("TEACHER"))
                    .andExpect(jsonPath("$.questions[4].feedback.stale").value(false))
                    .andExpect(jsonPath("$.canMarkReviewed").value(true));

            // Marca folha 1 como revisada (REVIEWED); aluno ainda NÃO a vê antes de publicar
            mockMvc.perform(post("/api/sheets/" + sheet1Id + "/review")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(AnswerSheetStatus.REVIEWED.name()))
                    .andExpect(jsonPath("$.raFinal").value("7160001"));

            assertThat(sheetRepository.findPublishedByStudentUserId(student1User.getId())).isEmpty();

            // Publica folhas revisadas da avaliação: folha 1 é publicada (publishedCount=1), folha 2 fica de fora (skippedCount=1)
            mockMvc.perform(post("/api/assessments/" + assessment.getId() + "/publish")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.publishedCount").value(1))
                    .andExpect(jsonPath("$.skippedCount").value(1))
                    .andExpect(jsonPath("$.skipped[0].sheetId").value(sheet2Id))
                    .andExpect(jsonPath("$.skipped[0].status").value(AnswerSheetStatus.AWAITING_REVIEW.name()));

            // CA-16.4: após publicar, o aluno vê a folha; após despublicar, volta a AWAITING_REVIEW e não vê mais
            List<AnswerSheet> visibleAfterPublish = sheetRepository.findPublishedByStudentUserId(student1User.getId());
            assertThat(visibleAfterPublish).extracting(AnswerSheet::getId).containsExactly(sheet1Id);

            mockMvc.perform(post("/api/sheets/" + sheet1Id + "/unpublish")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(AnswerSheetStatus.AWAITING_REVIEW.name()))
                    .andExpect(jsonPath("$.publishedAt").isEmpty());

            assertThat(sheetRepository.findPublishedByStudentUserId(student1User.getId())).isEmpty();
        } finally {
            sheetRepository.deleteAll();
            ensureCleanRas(List.of("7160001", "7160002"));
        }
    }

    @Test
    void ca16_6_teacherFromAnotherClassroomReceives404OnAllReviewAndPublishEndpoints() throws Exception {
        String ownerToken = registerAndLoginTeacher("prof.ca16.6.dono@utfpr.edu.br");
        String intruderToken = registerAndLoginTeacher("prof.ca16.6.outro@utfpr.edu.br");

        long classroomId = createClassroom(ownerToken, "AED CA-16.6", "2027/1");
        ensureCleanRas(List.of("7160006"));

        try {
            long studentId = createStudent(ownerToken, classroomId, "Lucas Prado", "7160006");
            Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
            Assessment assessment = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

            simulatedVlmProvider.enqueueRawOutputForPurpose(
                    VlmPurpose.READING,
                    buildReadingPayload("7160006", FICTIONAL_KEY));
            long sheetId = uploadPngBytes(
                    ownerToken,
                    assessment.getId(),
                    "folha_dono.png",
                    buildFakeValidPngBytes("ca16-6", 200));
            queueWorker.drainAvailableQueue();

            // Todos os 8 endpoints de revisão/publicação retornam 404 para professor de outra turma
            mockMvc.perform(get("/api/sheets/" + sheetId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + intruderToken))
                    .andExpect(status().isNotFound());

            mockMvc.perform(get("/api/sheets/" + sheetId + "/image")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + intruderToken))
                    .andExpect(status().isNotFound());

            mockMvc.perform(put("/api/sheets/" + sheetId + "/answers")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + intruderToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"studentId\":" + studentId + "}"))
                    .andExpect(status().isNotFound());

            mockMvc.perform(put("/api/sheets/" + sheetId + "/feedback/1")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + intruderToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"paragraph\":\"Tentativa intrusa\"}"))
                    .andExpect(status().isNotFound());

            mockMvc.perform(post("/api/sheets/" + sheetId + "/feedback/regenerate")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + intruderToken))
                    .andExpect(status().isNotFound());

            mockMvc.perform(post("/api/sheets/" + sheetId + "/review")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + intruderToken))
                    .andExpect(status().isNotFound());

            mockMvc.perform(post("/api/assessments/" + assessment.getId() + "/publish")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + intruderToken))
                    .andExpect(status().isNotFound());

            mockMvc.perform(post("/api/sheets/" + sheetId + "/unpublish")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + intruderToken))
                    .andExpect(status().isNotFound());
        } finally {
            sheetRepository.deleteAll();
            ensureCleanRas(List.of("7160006"));
        }
    }

    private String buildReadingPayload(String ra, List<String> classes) throws Exception {
        var root = objectMapper.createObjectNode();
        root.put("ra", ra);
        root.put("ra_confianca", 0.96);
        var arr = root.putArray("respostas");
        for (int i = 0; i < 10; i++) {
            var item = arr.addObject();
            item.put("questao", i + 1);
            item.put("marcacao", classes.get(i));
            item.put("confianca", 0.95);
        }
        return objectMapper.writeValueAsString(root);
    }

    private void ensureCleanRas(List<String> ras) {
        for (String ra : ras) {
            studentRepository.findByRa(ra).ifPresent(studentRepository::delete);
        }
        studentRepository.flush();
    }

    private long uploadPngBytes(String token, long assessmentId, String filename, byte[] pngBytes) throws Exception {
        MockMultipartFile file = new MockMultipartFile("files", filename, "image/png", pngBytes);
        MvcResult res = mockMvc.perform(multipart("/api/assessments/" + assessmentId + "/uploads")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acceptedCount").value(1))
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.path("accepted").get(0).get("id").asLong();
    }

    private static byte[] buildFakeValidPngBytes(String uniqueSeed, int targetBytes) {
        byte[] pngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        byte[] seedBytes = uniqueSeed.getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(targetBytes, 32));
        out.writeBytes(pngHeader);
        out.writeBytes(seedBytes);
        while (out.size() < targetBytes) {
            out.write(0x42);
        }
        return out.toByteArray();
    }

    private long createClassroom(String teacherToken, String name, String term) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/classrooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"term\":\"%s\"}".formatted(name, term)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createStudent(String teacherToken, long classroomId, String name, String ra) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/classrooms/" + classroomId + "/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"ra\":\"%s\"}".formatted(name, ra)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createStudentAndRegisterUser(
            String teacherToken,
            long classroomId,
            String name,
            String ra,
            String studentEmail) throws Exception {
        long studentId = createStudent(teacherToken, classroomId, name, ra);
        MvcResult inviteRes = mockMvc.perform(post("/api/students/" + studentId + "/invite")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken))
                .andExpect(status().isCreated())
                .andReturn();
        String code = objectMapper.readTree(inviteRes.getResponse().getContentAsString()).get("code").asText();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "%s",
                                  "email": "%s",
                                  "password": "Password123"
                                }
                                """.formatted(code, name, studentEmail)))
                .andExpect(status().isCreated());
        return studentId;
    }

    private String registerAndLoginTeacher(String email) throws Exception {
        String adminToken = loginToken("admin@edufeed.test", "test-only-placeholder");
        MvcResult inviteRes = mockMvc.perform(post("/api/admin/invites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isCreated())
                .andReturn();
        String code = objectMapper.readTree(inviteRes.getResponse().getContentAsString()).get("code").asText();

        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "Docente %s",
                                  "email": "%s",
                                  "password": "Password123"
                                }
                                """.formatted(code, email, email)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(regRes.getResponse().getContentAsString()).get("token").asText();
    }

    private String loginToken(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }
}
