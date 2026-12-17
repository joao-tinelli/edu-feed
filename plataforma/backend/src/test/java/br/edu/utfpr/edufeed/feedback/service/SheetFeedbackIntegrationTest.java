package br.edu.utfpr.edufeed.feedback.service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import br.edu.utfpr.edufeed.IntegrationTestBase;
import br.edu.utfpr.edufeed.assessment.domain.Assessment;
import br.edu.utfpr.edufeed.assessment.service.AssessmentSeedService;
import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.repository.AppUserRepository;
import br.edu.utfpr.edufeed.auth.service.LoginAttemptService;
import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import br.edu.utfpr.edufeed.classroom.repository.ClassroomRepository;
import br.edu.utfpr.edufeed.classroom.repository.StudentRepository;
import br.edu.utfpr.edufeed.feedback.domain.FeedbackSource;
import br.edu.utfpr.edufeed.feedback.domain.QuestionFeedback;
import br.edu.utfpr.edufeed.feedback.repository.QuestionFeedbackRepository;
import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.review.domain.ReviewFlag;
import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;
import br.edu.utfpr.edufeed.review.repository.ReviewFlagRepository;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus;
import br.edu.utfpr.edufeed.sheet.repository.AnswerSheetRepository;
import br.edu.utfpr.edufeed.sheet.service.SheetQueueWorker;
import br.edu.utfpr.edufeed.vlm.domain.VlmCall;
import br.edu.utfpr.edufeed.vlm.domain.VlmOutcome;
import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;
import br.edu.utfpr.edufeed.vlm.repository.VlmCallRepository;
import br.edu.utfpr.edufeed.vlm.service.SimulatedVlmProvider;
import br.edu.utfpr.edufeed.vlm.service.VlmProviderException;
import br.edu.utfpr.edufeed.vlm.service.VlmQuotaLimiter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Import(SheetFeedbackIntegrationTest.ControllableClockConfig.class)
class SheetFeedbackIntegrationTest extends IntegrationTestBase {

    // Gabarito oficial de avaliacao_ficticia_v1.json: C E E A E E B D C A
    private static final List<String> FICTIONAL_KEY = List.of(
            "C", "E", "E", "A", "E", "E", "B", "D", "C", "A");

    static final class TestMutableClock extends Clock {
        private final AtomicReference<Instant> nowRef =
                new AtomicReference<>(Instant.parse("2026-12-17T15:00:00Z"));
        private final ZoneId zone;

        TestMutableClock(ZoneId zone) {
            this.zone = zone;
        }

        void setInstant(Instant next) {
            nowRef.set(next);
        }

        void advance(Duration delta) {
            nowRef.updateAndGet(curr -> curr.plus(delta));
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            TestMutableClock copy = new TestMutableClock(zone);
            copy.setInstant(nowRef.get());
            return copy;
        }

        @Override
        public Instant instant() {
            return nowRef.get();
        }
    }

    @TestConfiguration
    static class ControllableClockConfig {
        @Bean
        @Primary
        TestMutableClock feedbackTestMutableClock() {
            return new TestMutableClock(ZoneId.of("UTC"));
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TestMutableClock mutableClock;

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
    private QuestionFeedbackRepository questionFeedbackRepository;

    @Autowired
    private ReviewFlagRepository reviewFlagRepository;

    @Autowired
    private VlmCallRepository vlmCallRepository;

    @Autowired
    private SimulatedVlmProvider simulatedVlmProvider;

    @Autowired
    private VlmQuotaLimiter quotaLimiter;

    @Autowired
    private SheetQueueWorker queueWorker;

    @Autowired
    private SheetFeedbackService sheetFeedbackService;

    @BeforeEach
    void setUp() {
        mutableClock.setInstant(Instant.parse("2026-12-17T15:00:00Z"));
        loginAttemptService.clearAll();
        simulatedVlmProvider.clearScriptedActions();
        quotaLimiter.resetAll();
        sheetRepository.deleteAll();
    }

    @AfterEach
    void tearDown() {
        simulatedVlmProvider.clearScriptedActions();
        quotaLimiter.resetAll();
        sheetRepository.deleteAll();
    }

    @Test
    void ca15_3_and_ca15_6_simulatedFeedbackPersistsTenLlmParagraphsMarksStaleOnAnswerChangeAndRegeneratesOnlyLlm()
            throws Exception {
        String email = "prof.ca15.3@utfpr.edu.br";
        String token = registerAndLoginTeacher(email);
        AppUser teacher = userRepository.findByEmail(email).orElseThrow();
        long classroomId = createClassroom(token, "AED CA-15.3", "2027/1");
        ensureCleanRas(List.of("7150001"));

        try {
            createStudent(token, classroomId, "Elena Ribeiro", "7150001");
            Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
            Assessment assessment = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

            // Q5 marcada B (errada, correta E), demais certas -> nota 9
            List<String> initialMarks = List.of("C", "E", "E", "A", "B", "E", "B", "D", "C", "A");
            simulatedVlmProvider.enqueueRawOutputForPurpose(
                    VlmPurpose.READING,
                    buildReadingPayload("7150001", initialMarks));

            long sheetId = uploadSinglePng(token, assessment.getId(), "ca15_3.png", "seed-ca15-3");
            queueWorker.drainAvailableQueue();

            // CA-15.3: 10 QuestionFeedback (source=LLM) ligados à VlmCall de purpose=FEEDBACK, sem sinais
            List<QuestionFeedback> feedbacks = questionFeedbackRepository
                    .findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId);
            assertThat(feedbacks).hasSize(10);
            Long firstFeedbackCallId = feedbacks.getFirst().getVlmCall().getId();
            assertThat(feedbacks).allSatisfy(qf -> {
                assertThat(qf.getSource()).isEqualTo(FeedbackSource.LLM);
                assertThat(qf.isStale()).isFalse();
                assertThat(qf.getVlmCall()).isNotNull();
                assertThat(qf.getVlmCall().getId()).isEqualTo(firstFeedbackCallId);
                assertThat(qf.getVlmCall().getPurpose()).isEqualTo(VlmPurpose.FEEDBACK);
                assertThat(qf.getParagraph()).isNotBlank();
            });
            assertThat(reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId)).isEmpty();

            // CA-15.6: professor edita manualmente o parágrafo da Q2 (vira TEACHER) e corrige marcação da Q5 de B para E
            String teacherCustomParagraphQ2 = "Parágrafo autoral do professor para a questão 2 (pilha LIFO).";
            sheetFeedbackService.saveTeacherParagraph(sheetId, 2, teacherCustomParagraphQ2);

            String oldQ5Paragraph = feedbacks.get(4).getParagraph();
            sheetFeedbackService.applyTeacherMarkChange(sheetId, 5, Mark.E, teacher);

            AnswerSheet updatedSheet = sheetRepository.findById(sheetId).orElseThrow();
            assertThat(updatedSheet.getScore()).isEqualTo(10);

            QuestionFeedback q5Stale = questionFeedbackRepository
                    .findByAnswerSheetIdAndQuestionNumber(sheetId, 5)
                    .orElseThrow();
            assertThat(q5Stale.isStale()).isTrue();

            QuestionFeedback q1Unchanged = questionFeedbackRepository
                    .findByAnswerSheetIdAndQuestionNumber(sheetId, 1)
                    .orElseThrow();
            assertThat(q1Unchanged.isStale()).isFalse();

            // Regenerar substitui apenas os parágrafos LLM (Q5 passa a falar de acerto e stale=false) e preserva Q2 (TEACHER)
            SheetFeedbackService.FeedbackGenerationOutcome regenOutcome =
                    sheetFeedbackService.regenerateFeedback(sheetId, false);
            assertThat(regenOutcome.succeeded()).isTrue();
            assertThat(regenOutcome.vlmCallId()).isNotEqualTo(firstFeedbackCallId);

            List<QuestionFeedback> afterRegen = questionFeedbackRepository
                    .findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId);
            QuestionFeedback q2After = afterRegen.get(1);
            assertThat(q2After.getSource()).isEqualTo(FeedbackSource.TEACHER);
            assertThat(q2After.getParagraph()).isEqualTo(teacherCustomParagraphQ2);
            assertThat(q2After.getVlmCall()).isNull();

            QuestionFeedback q5After = afterRegen.get(4);
            assertThat(q5After.getSource()).isEqualTo(FeedbackSource.LLM);
            assertThat(q5After.isStale()).isFalse();
            assertThat(q5After.getVlmCall().getId()).isEqualTo(regenOutcome.vlmCallId());
            assertThat(q5After.getParagraph()).isNotEqualTo(oldQ5Paragraph);
            assertThat(q5After.getParagraph()).contains("Você acertou");
        } finally {
            sheetRepository.deleteAll();
            ensureCleanRas(List.of("7150001"));
        }
    }

    @Test
    void ca15_4_and_ca15_5_incoherentParagraphsAreSavedButFlaggedWithQuestionLevelFeedbackPending() throws Exception {
        String token = registerAndLoginTeacher("prof.ca15.4@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-15.4", "2027/1");
        ensureCleanRas(List.of("7150004"));

        try {
            createStudent(token, classroomId, "Fábio Costa", "7150004");
            Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
            Assessment assessment = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

            // Q2 marcada B (correta E -> ERROU); Q3 marcada A (correta E -> ERROU); demais certas
            List<String> marks = List.of("C", "B", "A", "A", "E", "E", "B", "D", "C", "A");
            simulatedVlmProvider.enqueueRawOutputForPurpose(
                    VlmPurpose.READING,
                    buildReadingPayload("7150004", marks));

            // Resposta do LLM com:
            // - Q2 (CA-15.4): "Parabéns, você acertou!" numa questão errada
            // - Q3 (CA-15.5): cita alternativa D (não permitida, pois correta=E e marcada=A)
            ObjectNode root = objectMapper.createObjectNode();
            ArrayNode arr = root.putArray("feedbacks");
            for (int q = 1; q <= 10; q++) {
                String m = marks.get(q - 1);
                String c = FICTIONAL_KEY.get(q - 1);
                String res = m.equals(c) ? "ACERTOU" : "ERROU";
                ObjectNode item = arr.addObject();
                item.put("questao", q);
                item.put("marcada", m);
                item.put("correta", c);
                item.put("resultado", res);
                if (q == 2) {
                    item.put("texto", "Parabéns, você acertou! Revise a alternativa E.");
                } else if (q == 3) {
                    item.put("texto", "A alternativa A está errada e a alternativa D também; a correta é a E.");
                } else {
                    item.put("texto", "Você acertou: a alternativa " + c + " é a correta.");
                }
            }
            simulatedVlmProvider.enqueueRawOutputForPurpose(
                    VlmPurpose.FEEDBACK,
                    objectMapper.writeValueAsString(root));

            long sheetId = uploadSinglePng(token, assessment.getId(), "ca15_4_5.png", "seed-ca15-4");
            queueWorker.drainAvailableQueue();

            // Os 10 parágrafos são gravados (inclusive os incoerentes), mas Q2 e Q3 recebem FEEDBACK_PENDING
            List<QuestionFeedback> feedbacks = questionFeedbackRepository
                    .findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId);
            assertThat(feedbacks).hasSize(10);
            assertThat(feedbacks.get(1).getParagraph()).contains("Parabéns, você acertou!");
            assertThat(feedbacks.get(2).getParagraph()).contains("alternativa D");

            List<ReviewFlag> flags = reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId);
            assertThat(flags)
                    .extracting(f -> f.getType().name() + "@" + f.getQuestionNumber())
                    .containsExactly("FEEDBACK_PENDING@2", "FEEDBACK_PENDING@3");
        } finally {
            sheetRepository.deleteAll();
            ensureCleanRas(List.of("7150004"));
        }
    }

    @Test
    void ca15_7_and_ca15_8_malformedFirstAttemptRetriesImmediatelyRecordingTwoVlmCallsAndAcceptsTolerantStructure()
            throws Exception {
        String token = registerAndLoginTeacher("prof.ca15.8@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-15.8", "2027/1");
        ensureCleanRas(List.of("7150008"));

        try {
            createStudent(token, classroomId, "Gabriela Nunes", "7150008");
            Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
            Assessment assessment = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

            simulatedVlmProvider.enqueueRawOutputForPurpose(
                    VlmPurpose.READING,
                    buildReadingPayload("7150008", FICTIONAL_KEY));

            // 1ª tentativa de FEEDBACK: JSON malformado
            simulatedVlmProvider.enqueueRawOutputForPurpose(
                    VlmPurpose.FEEDBACK,
                    "{\"feedbacks\": [{\"questao\": 1, truncado...");

            // 2ª tentativa de FEEDBACK (CA-15.7 + CA-15.8): lista sem envelope "feedbacks" e com chave "text"
            ArrayNode bareTolerantArray = objectMapper.createArrayNode();
            for (int q = 1; q <= 10; q++) {
                String c = FICTIONAL_KEY.get(q - 1);
                ObjectNode item = bareTolerantArray.addObject();
                item.put("questao", q);
                item.put("marcada", c);
                item.put("correta", c);
                item.put("resultado", "ACERTOU");
                item.put("text", "Você acertou: a alternativa " + c + " está correta.");
            }
            simulatedVlmProvider.enqueueRawOutputForPurpose(
                    VlmPurpose.FEEDBACK,
                    objectMapper.writeValueAsString(bareTolerantArray));

            long sheetId = uploadSinglePng(token, assessment.getId(), "ca15_8.png", "seed-ca15-8");
            queueWorker.drainAvailableQueue();

            List<VlmCall> feedbackCalls = vlmCallRepository.findAll().stream()
                    .filter(c -> sheetId == (c.getAnswerSheetId() == null ? -1L : c.getAnswerSheetId()))
                    .filter(c -> c.getPurpose() == VlmPurpose.FEEDBACK)
                    .toList();
            assertThat(feedbackCalls).hasSize(2);
            assertThat(feedbackCalls.get(0).getJsonValid()).isFalse();
            assertThat(feedbackCalls.get(1).getJsonValid()).isTrue();

            assertThat(questionFeedbackRepository.findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId))
                    .hasSize(10);
            assertThat(reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId)).isEmpty();
        } finally {
            sheetRepository.deleteAll();
            ensureCleanRas(List.of("7150008"));
        }
    }

    @Test
    void feedback503LeavesSheetAwaitingReviewWithFeedbackPendingAndCompletesInBackgroundAfterBackoff()
            throws Exception {
        String token = registerAndLoginTeacher("prof.ca15.bg@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-15.BG", "2027/1");
        ensureCleanRas(List.of("7150009"));

        try {
            createStudent(token, classroomId, "Henrique Melo", "7150009");
            Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
            Assessment assessment = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

            simulatedVlmProvider.enqueueRawOutputForPurpose(
                    VlmPurpose.READING,
                    buildReadingPayload("7150009", FICTIONAL_KEY));
            simulatedVlmProvider.enqueueFailureForPurpose(
                    VlmPurpose.FEEDBACK,
                    new VlmProviderException(
                            "simulated",
                            503,
                            VlmOutcome.UNAVAILABLE,
                            "Modelo de feedback temporariamente indisponível (503).",
                            Duration.ofSeconds(30)));

            Instant t0 = mutableClock.instant();
            long sheetId = uploadSinglePng(token, assessment.getId(), "ca15_bg.png", "seed-ca15-bg");
            queueWorker.drainAvailableQueue();

            // A folha vai imediatamente para AWAITING_REVIEW com FEEDBACK_PENDING e retry agendado em +30 s
            AnswerSheet after503 = sheetRepository.findById(sheetId).orElseThrow();
            assertThat(after503.getStatus()).isEqualTo(AnswerSheetStatus.AWAITING_REVIEW);
            assertThat(after503.getScore()).isEqualTo(10);
            assertThat(after503.getFeedbackNextAttemptAt()).isEqualTo(t0.plusSeconds(30));
            assertThat(questionFeedbackRepository.findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId)).isEmpty();
            assertThat(reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId))
                    .extracting(ReviewFlag::getType)
                    .containsExactly(ReviewFlagType.FEEDBACK_PENDING);

            // Após 30 s, o trabalhador em segundo plano gera os 10 parágrafos e limpa FEEDBACK_PENDING
            mutableClock.advance(Duration.ofSeconds(31));
            assertThat(queueWorker.drainAvailableQueue()).isEqualTo(1);

            AnswerSheet recovered = sheetRepository.findById(sheetId).orElseThrow();
            assertThat(recovered.getFeedbackNextAttemptAt()).isNull();
            assertThat(questionFeedbackRepository.findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId))
                    .hasSize(10);
            assertThat(reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId)).isEmpty();
        } finally {
            sheetRepository.deleteAll();
            ensureCleanRas(List.of("7150009"));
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
