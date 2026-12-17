package br.edu.utfpr.edufeed.reading.service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import br.edu.utfpr.edufeed.IntegrationTestBase;
import br.edu.utfpr.edufeed.assessment.domain.Assessment;
import br.edu.utfpr.edufeed.assessment.service.AssessmentSeedService;
import br.edu.utfpr.edufeed.auth.service.LoginAttemptService;
import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import br.edu.utfpr.edufeed.classroom.repository.ClassroomRepository;
import br.edu.utfpr.edufeed.classroom.repository.StudentRepository;
import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.reading.domain.Reading;
import br.edu.utfpr.edufeed.reading.repository.ReadingRepository;
import br.edu.utfpr.edufeed.review.domain.ReviewFlag;
import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;
import br.edu.utfpr.edufeed.review.repository.ReviewFlagRepository;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSource;
import br.edu.utfpr.edufeed.sheet.domain.SheetAnswer;
import br.edu.utfpr.edufeed.sheet.repository.AnswerSheetRepository;
import br.edu.utfpr.edufeed.sheet.repository.SheetAnswerRepository;
import br.edu.utfpr.edufeed.sheet.service.SheetQueueWorker;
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

class ReadingScoringAndFlagsIntegrationTest extends IntegrationTestBase {

    // Gabarito oficial de avaliacao_ficticia_v1.json: C E E A E E B D C A
    private static final List<String> FICTIONAL_ANSWER_KEY = List.of(
            "C", "E", "E", "A", "E", "E", "B", "D", "C", "A");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LoginAttemptService loginAttemptService;

    @Autowired
    private ClassroomRepository classroomRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AssessmentSeedService assessmentSeedService;

    @Autowired
    private AnswerSheetRepository sheetRepository;

    @Autowired
    private SheetAnswerRepository sheetAnswerRepository;

    @Autowired
    private ReadingRepository readingRepository;

    @Autowired
    private ReviewFlagRepository reviewFlagRepository;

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
    void ca14_1_validReadingWithExistingRaAssociatesStudentCopiesTenVlmAnswersAndScoresTenOnFictionalAssessment()
            throws Exception {
        String token = registerAndLoginTeacher("prof.ca14.1@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-14.1", "2027/1");
        ensureCleanRas(List.of("7140001"));

        try {
            createStudent(token, classroomId, "Ana Carolina", "7140001");
            Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
            Assessment assessment = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

            simulatedVlmProvider.enqueueRawOutput(buildReadingPayload(
                    "7140001",
                    0.98,
                    FICTIONAL_ANSWER_KEY,
                    List.of(0.95, 0.96, 0.94, 0.97, 0.93, 0.91, 0.92, 0.95, 0.90, 0.99)));

            long sheetId = uploadSinglePng(token, assessment.getId(), "ca14_1.png", "seed-ca14-1");
            queueWorker.drainAvailableQueue();

            AnswerSheet sheet = sheetRepository.findByIdWithAssessmentAndClassroom(sheetId).orElseThrow();
            assertThat(sheet.getStatus()).isEqualTo(AnswerSheetStatus.AWAITING_REVIEW);
            assertThat(sheet.getStudent()).isNotNull();
            assertThat(sheet.getStudent().getRa()).isEqualTo("7140001");
            assertThat(sheet.getScore()).isEqualTo(10);

            List<SheetAnswer> answers = sheetAnswerRepository.findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId);
            assertThat(answers).hasSize(10);
            for (int i = 0; i < 10; i++) {
                assertThat(answers.get(i).getQuestionNumber()).isEqualTo(i + 1);
                assertThat(answers.get(i).getSource()).isEqualTo(AnswerSource.VLM);
                assertThat(answers.get(i).getMark()).isEqualTo(Mark.valueOf(FICTIONAL_ANSWER_KEY.get(i)));
            }

            assertThat(reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId)).isEmpty();

            mockMvc.perform(get("/api/assessments/" + assessment.getId() + "/sheets")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].score").value(10))
                    .andExpect(jsonPath("$[0].flagCount").value(0))
                    .andExpect(jsonPath("$[0].studentRa").value("7140001"));
        } finally {
            sheetRepository.deleteAll();
            ensureCleanRas(List.of("7140001"));
        }
    }

    @Test
    void ca14_2_and_ca14_3_questionMarkOrEightDigitRaProducesRaInvalidWithoutDiscardingMarksAndNotFoundProducesRaNotFound()
            throws Exception {
        String token = registerAndLoginTeacher("prof.ca14.2@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-14.2", "2027/1");
        Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
        Assessment assessment = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

        // CA-14.2: RA com '?' -> RA_INVALID, sem aluno, mas 8 acertos aproveitados
        List<String> eightCorrectMarks = List.of("C", "E", "E", "A", "E", "E", "B", "D", "B", "B");
        simulatedVlmProvider.enqueueRawOutput(buildReadingPayload(
                "12?4567",
                0.85,
                eightCorrectMarks,
                List.of(0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95)));
        long sheetQuestionMarkId = uploadSinglePng(token, assessment.getId(), "ca14_2.png", "seed-ca14-2");
        queueWorker.drainAvailableQueue();

        // CA-14.3: RA com 8 dígitos (caso observado no piloto) -> RA_INVALID, marcações aproveitadas (7 acertos)
        List<String> sevenCorrectMarks = List.of("C", "E", "E", "A", "E", "E", "B", "A", "B", "B");
        simulatedVlmProvider.enqueueRawOutput(buildReadingPayload(
                "12345678",
                0.82,
                sevenCorrectMarks,
                List.of(0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95)));
        long sheetEightDigitsId = uploadSinglePng(token, assessment.getId(), "ca14_3.png", "seed-ca14-3");
        queueWorker.drainAvailableQueue();

        // RA de 7 dígitos bem formado mas não cadastrado na turma -> RA_NOT_FOUND
        simulatedVlmProvider.enqueueRawOutput(buildReadingPayload(
                "9998887",
                0.91,
                FICTIONAL_ANSWER_KEY,
                List.of(0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95)));
        long sheetNotFoundId = uploadSinglePng(token, assessment.getId(), "ca14_notfound.png", "seed-ca14-nf");
        queueWorker.drainAvailableQueue();

        AnswerSheet s1 = sheetRepository.findByIdWithAssessmentAndClassroom(sheetQuestionMarkId).orElseThrow();
        assertThat(s1.getStudent()).isNull();
        assertThat(s1.getScore()).isEqualTo(8);
        assertThat(sheetAnswerRepository.findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetQuestionMarkId))
                .hasSize(10);
        assertThat(reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetQuestionMarkId))
                .extracting(ReviewFlag::getType)
                .containsExactly(ReviewFlagType.RA_INVALID);

        AnswerSheet s2 = sheetRepository.findByIdWithAssessmentAndClassroom(sheetEightDigitsId).orElseThrow();
        assertThat(s2.getStudent()).isNull();
        assertThat(s2.getScore()).isEqualTo(7);
        assertThat(sheetAnswerRepository.findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetEightDigitsId))
                .hasSize(10);
        assertThat(reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetEightDigitsId))
                .extracting(ReviewFlag::getType)
                .containsExactly(ReviewFlagType.RA_INVALID);

        AnswerSheet s3 = sheetRepository.findByIdWithAssessmentAndClassroom(sheetNotFoundId).orElseThrow();
        assertThat(s3.getStudent()).isNull();
        assertThat(s3.getScore()).isEqualTo(10);
        assertThat(reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetNotFoundId))
                .extracting(ReviewFlag::getType)
                .containsExactly(ReviewFlagType.RA_NOT_FOUND);
    }

    @Test
    void ca14_4_twoSheetsWithSameRaBothReceiveRaDuplicateAndReprocessingReconcilesDuplicate() throws Exception {
        String token = registerAndLoginTeacher("prof.ca14.4@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-14.4", "2027/1");
        ensureCleanRas(List.of("7140004", "7140005"));

        try {
            createStudent(token, classroomId, "Bruno Lima", "7140004");
            createStudent(token, classroomId, "Carla Dias", "7140005");
            Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
            Assessment assessment = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

            // Primeira folha com RA 7140004: ainda sem duplicidade
            simulatedVlmProvider.enqueueRawOutput(buildReadingPayload(
                    "7140004",
                    0.95,
                    FICTIONAL_ANSWER_KEY,
                    List.of(0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95)));
            long sheet1 = uploadSinglePng(token, assessment.getId(), "dup1.png", "seed-ca14-4a");
            queueWorker.drainAvailableQueue();
            assertThat(reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheet1)).isEmpty();

            // Segunda folha com o mesmo RA 7140004: AMBAS passam a ter RA_DUPLICATE
            simulatedVlmProvider.enqueueRawOutput(buildReadingPayload(
                    "7140004",
                    0.93,
                    FICTIONAL_ANSWER_KEY,
                    List.of(0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95)));
            long sheet2 = uploadSinglePng(token, assessment.getId(), "dup2.png", "seed-ca14-4b");
            queueWorker.drainAvailableQueue();

            assertThat(reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheet1))
                    .extracting(ReviewFlag::getType)
                    .containsExactly(ReviewFlagType.RA_DUPLICATE);
            assertThat(reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheet2))
                    .extracting(ReviewFlag::getType)
                    .containsExactly(ReviewFlagType.RA_DUPLICATE);

            // Ao reprocessar a segunda folha com outro RA (7140005), RA_DUPLICATE desaparece das duas
            simulatedVlmProvider.enqueueRawOutput(buildReadingPayload(
                    "7140005",
                    0.96,
                    FICTIONAL_ANSWER_KEY,
                    List.of(0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95)));
            mockMvc.perform(post("/api/sheets/" + sheet2 + "/reprocess")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(AnswerSheetStatus.QUEUED.name()));

            assertThat(reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheet1)).isEmpty();

            queueWorker.drainAvailableQueue();
            assertThat(reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheet1)).isEmpty();
            assertThat(reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheet2)).isEmpty();
        } finally {
            sheetRepository.deleteAll();
            ensureCleanRas(List.of("7140004", "7140005"));
        }
    }

    @Test
    void ca14_5_invalidJsonRecordsInvalidReadingZeroScoreTenIllegibleAnswersAndJsonInvalidFlagInAwaitingReview()
            throws Exception {
        String token = registerAndLoginTeacher("prof.ca14.5@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-14.5", "2027/1");
        Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
        Assessment assessment = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

        simulatedVlmProvider.enqueueRawOutput("resposta truncada sem json valido {{{");
        long sheetId = uploadSinglePng(token, assessment.getId(), "json_invalido.png", "seed-ca14-5");

        queueWorker.drainAvailableQueue();

        AnswerSheet sheet = sheetRepository.findByIdWithAssessmentAndClassroom(sheetId).orElseThrow();
        assertThat(sheet.getStatus()).isEqualTo(AnswerSheetStatus.AWAITING_REVIEW);
        assertThat(sheet.getStudent()).isNull();
        assertThat(sheet.getScore()).isZero();

        List<Reading> readings = readingRepository.findAllByAnswerSheetIdWithAnswersOrderByLatest(sheetId);
        assertThat(readings).hasSize(1);
        assertThat(readings.getFirst().isJsonValid()).isFalse();
        assertThat(readings.getFirst().getAnswers()).isEmpty();

        List<SheetAnswer> sheetAnswers = sheetAnswerRepository.findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId);
        assertThat(sheetAnswers).hasSize(10);
        assertThat(sheetAnswers)
                .allSatisfy(ans -> {
                    assertThat(ans.getMark()).isEqualTo(Mark.ILLEGIBLE);
                    assertThat(ans.getSource()).isEqualTo(AnswerSource.VLM);
                });

        List<ReviewFlag> flags = reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId);
        assertThat(flags).hasSize(1);
        assertThat(flags.getFirst().getType()).isEqualTo(ReviewFlagType.JSON_INVALID);
        assertThat(flags.getFirst().getQuestionNumber()).isNull();
        assertThat(flags.getFirst().isResolved()).isFalse();
    }

    @Test
    void ca14_6_and_ca14_7_lowConfidenceAndMarkClassFlagsFollowThresholdsAndZeroScoringRules() throws Exception {
        String token = registerAndLoginTeacher("prof.ca14.6@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-14.6", "2027/1");
        ensureCleanRas(List.of("7140006"));

        try {
            createStudent(token, classroomId, "Diego Martins", "7140006");
            Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
            Assessment assessment = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

            // Gabarito fictício: C E E A E E B D C A
            // Q1: C (conf 0.65 -> LOW_CONFIDENCE, +1 ponto)
            // Q2: E (conf 0.70 -> sem sinal, +1 ponto)
            // Q3: BRANCO (conf 0.92 -> sem sinal, 0 pontos)
            // Q4: MULTIPLA (conf 0.88 -> MULTIPLE, 0 pontos)
            // Q5: ILEGIVEL (conf 0.80 -> ILLEGIBLE, 0 pontos)
            // Q6..Q10: E B D C A (conf 0.95 -> sem sinal, +5 pontos) => nota esperada = 7
            List<String> marks = List.of(
                    "C", "E", "BRANCO", "MULTIPLA", "ILEGIVEL", "E", "B", "D", "C", "A");
            List<Double> confidences = List.of(
                    0.65, 0.70, 0.92, 0.88, 0.80, 0.95, 0.95, 0.95, 0.95, 0.95);

            simulatedVlmProvider.enqueueRawOutput(buildReadingPayload("7140006", 0.70, marks, confidences));
            long sheetId = uploadSinglePng(token, assessment.getId(), "ca14_6_7.png", "seed-ca14-6");

            queueWorker.drainAvailableQueue();

            AnswerSheet sheet = sheetRepository.findById(sheetId).orElseThrow();
            assertThat(sheet.getScore()).isEqualTo(7);

            List<ReviewFlag> flags = reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId);
            assertThat(flags)
                    .extracting(f -> f.getType().name() + "@" + f.getQuestionNumber())
                    .containsExactly(
                            "LOW_CONFIDENCE@1",
                            "MULTIPLE@4",
                            "ILLEGIBLE@5");

            mockMvc.perform(get("/api/assessments/" + assessment.getId() + "/sheets")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].score").value(7))
                    .andExpect(jsonPath("$[0].flagCount").value(3));
        } finally {
            sheetRepository.deleteAll();
            ensureCleanRas(List.of("7140006"));
        }
    }

    private String buildReadingPayload(
            String ra,
            double raConfidence,
            List<String> classes,
            List<Double> confidences) throws Exception {
        var root = objectMapper.createObjectNode();
        root.put("ra", ra);
        root.put("ra_confianca", raConfidence);
        var arr = root.putArray("respostas");
        for (int i = 0; i < 10; i++) {
            var item = arr.addObject();
            item.put("questao", i + 1);
            item.put("marcacao", classes.get(i));
            item.put("confianca", confidences.get(i));
        }
        return objectMapper.writeValueAsString(root);
    }

    private void ensureCleanRas(List<String> ras) {
        for (String ra : ras) {
            studentRepository.findByRa(ra).ifPresent(studentRepository::delete);
        }
        studentRepository.flush();
    }

    private long uploadSinglePng(String token, long assessmentId, String filename, String seed) throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "files", filename, "image/png", buildFakeValidPngBytes(seed, 180));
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

    private void createStudent(String teacherToken, long classroomId, String name, String ra) throws Exception {
        mockMvc.perform(post("/api/classrooms/" + classroomId + "/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"ra\":\"%s\"}".formatted(name, ra)))
                .andExpect(status().isCreated());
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
