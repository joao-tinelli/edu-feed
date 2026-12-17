package br.edu.utfpr.edufeed.sheet.web;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import br.edu.utfpr.edufeed.IntegrationTestBase;
import br.edu.utfpr.edufeed.assessment.domain.Assessment;
import br.edu.utfpr.edufeed.assessment.service.AssessmentSeedService;
import br.edu.utfpr.edufeed.auth.service.LoginAttemptService;
import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import br.edu.utfpr.edufeed.classroom.repository.ClassroomRepository;
import br.edu.utfpr.edufeed.classroom.repository.StudentRepository;
import br.edu.utfpr.edufeed.reading.domain.Reading;
import br.edu.utfpr.edufeed.reading.repository.ReadingRepository;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus;
import br.edu.utfpr.edufeed.sheet.repository.AnswerSheetRepository;
import br.edu.utfpr.edufeed.sheet.service.SheetClaimService;
import br.edu.utfpr.edufeed.sheet.service.SheetProcessingService;
import br.edu.utfpr.edufeed.sheet.service.SheetQueueWorker;
import br.edu.utfpr.edufeed.sheet.service.StuckSheetRecoveryRunner;
import br.edu.utfpr.edufeed.vlm.domain.VlmCall;
import br.edu.utfpr.edufeed.vlm.domain.VlmOutcome;
import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;
import br.edu.utfpr.edufeed.vlm.repository.VlmCallRepository;
import br.edu.utfpr.edufeed.vlm.service.ReadingVlmOutputParser;
import br.edu.utfpr.edufeed.vlm.service.SimulatedVlmProvider;
import br.edu.utfpr.edufeed.vlm.service.VlmProviderException;
import br.edu.utfpr.edufeed.vlm.service.VlmQuotaLimiter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Import(SheetUploadAndQueueIntegrationTest.ControllableClockConfig.class)
@TestPropertySource(properties = "edufeed.storage.upload-max-mb=1")
class SheetUploadAndQueueIntegrationTest extends IntegrationTestBase {

    static final class TestMutableClock extends Clock {
        private final AtomicReference<Instant> nowRef =
                new AtomicReference<>(Instant.parse("2026-12-16T18:00:00Z"));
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
        TestMutableClock testMutableClock() {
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
    private VlmCallRepository vlmCallRepository;

    @Autowired
    private SimulatedVlmProvider simulatedVlmProvider;

    @Autowired
    private VlmQuotaLimiter quotaLimiter;

    @Autowired
    private SheetQueueWorker queueWorker;

    @Autowired
    private SheetClaimService claimService;

    @Autowired
    private SheetProcessingService processingService;

    @Autowired
    private StuckSheetRecoveryRunner stuckSheetRecoveryRunner;

    @BeforeEach
    void setUp() {
        mutableClock.setInstant(Instant.parse("2026-12-16T18:00:00Z"));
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
    void ca13_1_uploadingThreeFixtureImagesReachesAwaitingReviewMatchesGabaritoRealAndLocksAssessmentDraft()
            throws Exception {
        String token = registerAndLoginTeacher("prof.ca13.1@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-13.1", "2027/1");

        // Garante isolamento de RAs globais entre suítes e cadastra alunos com os RAs de gabarito_real.json
        for (String ra : List.of("1063269", "9020139", "0281266")) {
            studentRepository.findByRa(ra).ifPresent(studentRepository::delete);
        }
        studentRepository.flush();

        try {
            createStudent(token, classroomId, "Aluno G001", "1063269");
            createStudent(token, classroomId, "Aluno G002", "9020139");
            createStudent(token, classroomId, "Aluno G003", "0281266");

            Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
            Assessment readyAssessment = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

            MockMultipartFile g001 = loadFixtureMultipart("G001_boa.jpg");
            MockMultipartFile g002 = loadFixtureMultipart("G002_ruim.jpg");
            MockMultipartFile g003 = loadFixtureMultipart("G003_pessima.jpg");

            mockMvc.perform(multipart("/api/assessments/" + readyAssessment.getId() + "/uploads")
                            .file(g001)
                            .file(g002)
                            .file(g003)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.acceptedCount").value(3))
                    .andExpect(jsonPath("$.rejectedCount").value(0));

            // Com folhas enviadas, a avaliação não pode mais voltar para DRAFT (porta AssessmentSheetPort)
            mockMvc.perform(post("/api/assessments/" + readyAssessment.getId() + "/draft")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("ASSESSMENT_HAS_SHEETS"));

            int processed = queueWorker.drainAvailableQueue();
            assertThat(processed).isEqualTo(3);

            MvcResult listRes = mockMvc.perform(get("/api/assessments/" + readyAssessment.getId() + "/sheets")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(3))
                    .andReturn();

            JsonNode sheetsJson = objectMapper.readTree(listRes.getResponse().getContentAsString());
            JsonNode gabaritoReal = objectMapper.readTree(
                    Files.readString(Path.of("src/test/resources/fixtures/imagens/gabarito_real.json")));

            for (JsonNode sheetNode : sheetsJson) {
                assertThat(sheetNode.get("status").asText()).isEqualTo(AnswerSheetStatus.AWAITING_REVIEW.name());
                assertThat(sheetNode.get("jsonValid").asBoolean()).isTrue();
                assertThat(sheetNode.get("studentId").isNumber()).isTrue();

                long sheetId = sheetNode.get("id").asLong();
                String filename = sheetNode.get("originalFilename").asText();
                String fixtureId = filename.replace(".jpg", "");
                JsonNode expected = gabaritoReal.get(fixtureId);

                List<Reading> readings = readingRepository.findAllByAnswerSheetIdWithAnswersOrderByLatest(sheetId);
                assertThat(readings).hasSize(1);
                Reading reading = readings.getFirst();
                assertThat(reading.isJsonValid()).isTrue();
                assertThat(reading.getRaRead()).isEqualTo(expected.get("ra").asText());

                List<String> expectedClasses = new ArrayList<>();
                expected.get("classes").forEach(c -> expectedClasses.add(c.asText()));
                List<String> actualClasses = reading.getAnswers().stream()
                        .map(a -> ReadingVlmOutputParser.mapDomainMarkToPrompt(a.getMark()))
                        .toList();
                assertThat(actualClasses).isEqualTo(expectedClasses);
            }
        } finally {
            sheetRepository.deleteAll();
            for (String ra : List.of("1063269", "9020139", "0281266")) {
                studentRepository.findByRa(ra).ifPresent(studentRepository::delete);
            }
            studentRepository.flush();
        }
    }

    @Test
    void ca13_2_and_ca13_3_rejectsTextDisguisedAsJpgOversizedFileAndDuplicatesAcceptingRemainingValidFiles()
            throws Exception {
        String token = registerAndLoginTeacher("prof.ca13.2@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-13.2", "2027/1");

        // Avaliação em DRAFT recusa upload com 409
        MvcResult draftAssRes = mockMvc.perform(post("/api/classrooms/" + classroomId + "/assessments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Rascunho sem envio\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long draftAssessmentId = objectMapper.readTree(draftAssRes.getResponse().getContentAsString()).get("id").asLong();

        MockMultipartFile validPng = new MockMultipartFile(
                "files", "valida_1.png", "image/png", buildFakeValidPngBytes("img-1", 128));

        mockMvc.perform(multipart("/api/assessments/" + draftAssessmentId + "/uploads")
                        .file(validPng)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ASSESSMENT_NOT_READY_FOR_UPLOAD"));

        // Cria avaliação READY
        Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
        Assessment ready = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

        MockMultipartFile fakeTextJpg = new MockMultipartFile(
                "files",
                "falsa.jpg",
                "image/jpeg",
                "isto na verdade e um arquivo de texto".getBytes(StandardCharsets.UTF_8));
        MockMultipartFile oversizedPng = new MockMultipartFile(
                "files",
                "acima_limite.png",
                "image/png",
                buildFakeValidPngBytes("oversized", 1_200_000)); // > 1 MB configurado no teste
        MockMultipartFile validPng2 = new MockMultipartFile(
                "files",
                "valida_2.png",
                "image/png",
                buildFakeValidPngBytes("img-2", 256));

        // CA-13.2: rejeita falsa.jpg e acima_limite.png, mas aceita valida_1.png e valida_2.png no mesmo envio
        mockMvc.perform(multipart("/api/assessments/" + ready.getId() + "/uploads")
                        .file(fakeTextJpg)
                        .file(oversizedPng)
                        .file(validPng)
                        .file(validPng2)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acceptedCount").value(2))
                .andExpect(jsonPath("$.rejectedCount").value(2))
                .andExpect(jsonPath("$.rejected[0].filename").value("falsa.jpg"))
                .andExpect(jsonPath("$.rejected[1].filename").value("acima_limite.png"));

        // CA-13.3: reenviar a mesma imagem para a mesma avaliação é rejeitado como duplicado
        mockMvc.perform(multipart("/api/assessments/" + ready.getId() + "/uploads")
                        .file(validPng)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acceptedCount").value(0))
                .andExpect(jsonPath("$.rejectedCount").value(1))
                .andExpect(jsonPath("$.rejected[0].reason").value(
                        org.hamcrest.Matchers.containsString("duplicado")));
    }

    @Test
    void ca13_4_simulated503MarksSheetUnavailableWithFutureRetryAndCompletesOnceAvailable() throws Exception {
        String token = registerAndLoginTeacher("prof.ca13.4@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-13.4", "2027/1");
        Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
        Assessment ready = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

        MockMultipartFile img = new MockMultipartFile(
                "files", "folha_503.png", "image/png", buildFakeValidPngBytes("503-case", 200));

        MvcResult upRes = mockMvc.perform(multipart("/api/assessments/" + ready.getId() + "/uploads")
                        .file(img)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        long sheetId = objectMapper.readTree(upRes.getResponse().getContentAsString())
                .path("accepted").get(0).get("id").asLong();

        Instant t0 = mutableClock.instant();
        simulatedVlmProvider.enqueueFailure(new VlmProviderException(
                "simulated", 503, VlmOutcome.UNAVAILABLE, "Serviço sobrecarregado (503).", Duration.ofSeconds(30)));

        queueWorker.pollAndProcessBatch();

        AnswerSheet after503 = sheetRepository.findById(sheetId).orElseThrow();
        assertThat(after503.getStatus()).isEqualTo(AnswerSheetStatus.UNAVAILABLE);
        assertThat(after503.getNextAttemptAt()).isEqualTo(t0.plusSeconds(30));

        List<VlmCall> callsAfterFirst = vlmCallRepository.findAll().stream()
                .filter(c -> sheetId == (c.getAnswerSheetId() == null ? -1L : c.getAnswerSheetId()))
                .toList();
        assertThat(callsAfterFirst).hasSize(1);
        assertThat(callsAfterFirst.getFirst().getOutcome()).isEqualTo(VlmOutcome.UNAVAILABLE);

        // Antes de next_attempt_at não é reprocessada
        mutableClock.advance(Duration.ofSeconds(15));
        assertThat(queueWorker.pollAndProcessBatch()).isZero();

        // Após 30 s, o simulado volta a responder 200 e a folha conclui em AWAITING_REVIEW
        mutableClock.advance(Duration.ofSeconds(16));
        assertThat(queueWorker.pollAndProcessBatch()).isEqualTo(1);

        AnswerSheet recovered = sheetRepository.findById(sheetId).orElseThrow();
        assertThat(recovered.getStatus()).isEqualTo(AnswerSheetStatus.AWAITING_REVIEW);

        List<VlmCall> allReadingCalls = vlmCallRepository.findAll().stream()
                .filter(c -> sheetId == (c.getAnswerSheetId() == null ? -1L : c.getAnswerSheetId()))
                .filter(c -> c.getPurpose() == VlmPurpose.READING)
                .toList();
        assertThat(allReadingCalls).hasSize(2);
    }

    @Test
    void ca13_5_perDay429PausesModelUntilPacificMidnightWithInjectedClock() throws Exception {
        // 2026-12-16 15:00 PST (America/Los_Angeles) = 2026-12-16T23:00:00Z
        Instant pacificAfternoon = ZonedDateTime.of(2026, 12, 16, 15, 0, 0, 0, VlmCall.PACIFIC_ZONE).toInstant();
        Instant pacificMidnight = ZonedDateTime.of(2026, 12, 17, 0, 0, 0, 0, VlmCall.PACIFIC_ZONE).toInstant();
        mutableClock.setInstant(pacificAfternoon);

        String token = registerAndLoginTeacher("prof.ca13.5@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-13.5", "2027/1");
        Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
        Assessment ready = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

        MockMultipartFile img1 = new MockMultipartFile(
                "files", "qday1.png", "image/png", buildFakeValidPngBytes("qday-1", 150));
        MockMultipartFile img2 = new MockMultipartFile(
                "files", "qday2.png", "image/png", buildFakeValidPngBytes("qday-2", 150));

        MvcResult upRes = mockMvc.perform(multipart("/api/assessments/" + ready.getId() + "/uploads")
                        .file(img1)
                        .file(img2)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode accepted = objectMapper.readTree(upRes.getResponse().getContentAsString()).path("accepted");
        long sheet1 = accepted.get(0).get("id").asLong();
        long sheet2 = accepted.get(1).get("id").asLong();

        simulatedVlmProvider.enqueueFailure(new VlmProviderException(
                "simulated", 429, VlmOutcome.QUOTA_DAY, "Cota diária do modelo esgotada (429 PerDay).", null));

        // Reclama e processa folha 1 primeiro para disparar a pausa do modelo
        List<Long> firstClaim = claimService.claimNextBatch(1);
        assertThat(firstClaim).containsExactly(sheet1);
        processingService.processClaimedSheet(sheet1);

        assertThat(quotaLimiter.getPausedUntil("gemma-4-31b-it")).contains(pacificMidnight);
        assertThat(sheetRepository.findById(sheet1).orElseThrow().getNextAttemptAt()).isEqualTo(pacificMidnight);

        // Folha 2 também é adiada até a meia-noite do Pacífico sem fazer nova chamada HTTP
        List<Long> secondClaim = claimService.claimNextBatch(1);
        assertThat(secondClaim).containsExactly(sheet2);
        processingService.processClaimedSheet(sheet2);
        assertThat(sheetRepository.findById(sheet2).orElseThrow().getNextAttemptAt()).isEqualTo(pacificMidnight);

        // Na virada da meia-noite do Pacífico, ambas são processadas com sucesso
        mutableClock.setInstant(pacificMidnight);
        assertThat(queueWorker.drainAvailableQueue()).isEqualTo(2);
        assertThat(sheetRepository.findById(sheet1).orElseThrow().getStatus())
                .isEqualTo(AnswerSheetStatus.AWAITING_REVIEW);
        assertThat(sheetRepository.findById(sheet2).orElseThrow().getStatus())
                .isEqualTo(AnswerSheetStatus.AWAITING_REVIEW);
    }

    @Test
    void ca13_6_and_ca13_7_error400FailsAndReprocessRequeuesAndStuckProcessingRecoversOnStartup() throws Exception {
        String token = registerAndLoginTeacher("prof.ca13.6@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-13.6", "2027/1");
        Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
        Assessment ready = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

        MockMultipartFile img = new MockMultipartFile(
                "files", "erro400.png", "image/png", buildFakeValidPngBytes("err-400", 160));
        MvcResult upRes = mockMvc.perform(multipart("/api/assessments/" + ready.getId() + "/uploads")
                        .file(img)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        long sheetId = objectMapper.readTree(upRes.getResponse().getContentAsString())
                .path("accepted").get(0).get("id").asLong();

        // CA-13.6: erro 400 leva a FAILED com last_error legível; POST /reprocess recoloca em QUEUED
        simulatedVlmProvider.enqueueFailure(new VlmProviderException(
                "simulated",
                400,
                VlmOutcome.CONFIG_ERROR,
                "Erro de configuração ou requisição recusada pelo provedor VLM (HTTP 400).",
                null));

        queueWorker.drainAvailableQueue();

        AnswerSheet failed = sheetRepository.findById(sheetId).orElseThrow();
        assertThat(failed.getStatus()).isEqualTo(AnswerSheetStatus.FAILED);
        assertThat(failed.getLastError()).contains("HTTP 400");

        mockMvc.perform(post("/api/sheets/" + sheetId + "/reprocess")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(AnswerSheetStatus.QUEUED.name()))
                .andExpect(jsonPath("$.lastError").isEmpty());

        // CA-13.7: simula folha presa em PROCESSING há mais de 10 minutos e executa o runner de subida
        List<Long> claimed = claimService.claimNextBatch(1);
        assertThat(claimed).containsExactly(sheetId);
        assertThat(sheetRepository.findById(sheetId).orElseThrow().getStatus())
                .isEqualTo(AnswerSheetStatus.PROCESSING);

        // Com 5 minutos ainda não é considerada presa
        mutableClock.advance(Duration.ofMinutes(5));
        stuckSheetRecoveryRunner.run(null);
        assertThat(sheetRepository.findById(sheetId).orElseThrow().getStatus())
                .isEqualTo(AnswerSheetStatus.PROCESSING);

        // Após 11 minutos (> 10 min), volta para QUEUED na recuperação de subida
        mutableClock.advance(Duration.ofMinutes(6));
        stuckSheetRecoveryRunner.run(null);
        assertThat(sheetRepository.findById(sheetId).orElseThrow().getStatus())
                .isEqualTo(AnswerSheetStatus.QUEUED);

        // Processa normalmente após recuperação
        queueWorker.drainAvailableQueue();
        assertThat(sheetRepository.findById(sheetId).orElseThrow().getStatus())
                .isEqualTo(AnswerSheetStatus.AWAITING_REVIEW);
    }

    @Test
    void ca13_9_concurrentWorkersNeverProcessSameSheetUsingSkipLockedAndAdminCanQueryVlmCalls() throws Exception {
        String tokenA = registerAndLoginTeacher("prof.ca13.9a@utfpr.edu.br");
        String tokenB = registerAndLoginTeacher("prof.ca13.9b@utfpr.edu.br");
        String adminToken = loginToken("admin@edufeed.test", "test-only-placeholder");

        long classroomId = createClassroom(tokenA, "AED CA-13.9", "2027/1");
        Classroom classroom = classroomRepository.findById(classroomId).orElseThrow();
        Assessment ready = assessmentSeedService.seedFictionalAssessmentInClassroom(classroom);

        var multipartReq = multipart("/api/assessments/" + ready.getId() + "/uploads");
        for (int i = 0; i < 8; i++) {
            multipartReq.file(new MockMultipartFile(
                    "files",
                    "concorrente_" + i + ".png",
                    "image/png",
                    buildFakeValidPngBytes("concurrent-" + i, 180)));
        }

        MvcResult upRes = mockMvc.perform(multipartReq.header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acceptedCount").value(8))
                .andReturn();

        List<Long> uploadedIds = new ArrayList<>();
        for (JsonNode n : objectMapper.readTree(upRes.getResponse().getContentAsString()).path("accepted")) {
            uploadedIds.add(n.get("id").asLong());
        }

        // 4 threads concorrentes disputando os lotes simultaneamente via SKIP LOCKED
        Map<Long, AtomicInteger> claimCounts = new ConcurrentHashMap<>();
        CountDownLatch startGate = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        List<Future<?>> futures = new ArrayList<>();

        for (int w = 0; w < 4; w++) {
            futures.add(pool.submit(() -> {
                try {
                    startGate.await();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return;
                }
                while (true) {
                    List<Long> claimed = claimService.claimNextBatch(2);
                    if (claimed.isEmpty()) {
                        break;
                    }
                    for (Long id : claimed) {
                        claimCounts.computeIfAbsent(id, k -> new AtomicInteger()).incrementAndGet();
                        processingService.processClaimedSheet(id);
                    }
                }
            }));
        }

        startGate.countDown();
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();

        for (Long id : uploadedIds) {
            assertThat(claimCounts.get(id)).isNotNull();
            assertThat(claimCounts.get(id).get()).as("sheetId=%d processada apenas uma vez", id).isEqualTo(1);
            assertThat(sheetRepository.findById(id).orElseThrow().getStatus())
                    .isEqualTo(AnswerSheetStatus.AWAITING_REVIEW);
        }

        // Controle de acesso: Professor B recebe 404 nas folhas de A; Professor recebe 403 em /api/admin/vlm-calls; Admin consulta VlmCalls
        mockMvc.perform(get("/api/assessments/" + ready.getId() + "/sheets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/sheets/" + uploadedIds.getFirst() + "/reprocess")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/admin/vlm-calls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/vlm-calls")
                        .param("purpose", VlmPurpose.READING.name())
                        .param("model", "gemma-4-31b-it")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(org.hamcrest.Matchers.greaterThanOrEqualTo(8)));
    }

    private static MockMultipartFile loadFixtureMultipart(String filename) throws Exception {
        byte[] bytes = Files.readAllBytes(Path.of("src/test/resources/fixtures/imagens/" + filename));
        return new MockMultipartFile("files", filename, "image/jpeg", bytes);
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
