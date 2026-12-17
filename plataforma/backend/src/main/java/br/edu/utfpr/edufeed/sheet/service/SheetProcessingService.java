package br.edu.utfpr.edufeed.sheet.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import br.edu.utfpr.edufeed.classroom.domain.Student;
import br.edu.utfpr.edufeed.classroom.repository.StudentRepository;
import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import br.edu.utfpr.edufeed.feedback.service.SheetFeedbackService;
import br.edu.utfpr.edufeed.reading.domain.Reading;
import br.edu.utfpr.edufeed.reading.domain.ReadingAnswer;
import br.edu.utfpr.edufeed.reading.repository.ReadingRepository;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus;
import br.edu.utfpr.edufeed.sheet.repository.AnswerSheetRepository;
import br.edu.utfpr.edufeed.storage.ImageStorage;
import br.edu.utfpr.edufeed.vlm.domain.VlmCall;
import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;
import br.edu.utfpr.edufeed.vlm.service.PromptTemplateService;
import br.edu.utfpr.edufeed.vlm.service.ReadingVlmOutputParser;
import br.edu.utfpr.edufeed.vlm.service.VlmCallRecorder;
import br.edu.utfpr.edufeed.vlm.service.VlmCostCalculator;
import br.edu.utfpr.edufeed.vlm.service.VlmProperties;
import br.edu.utfpr.edufeed.vlm.service.VlmProvider;
import br.edu.utfpr.edufeed.vlm.service.VlmProviderException;
import br.edu.utfpr.edufeed.vlm.service.VlmQuotaLimiter;
import br.edu.utfpr.edufeed.vlm.service.VlmRequest;
import br.edu.utfpr.edufeed.vlm.service.VlmResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Executa o processamento completo de uma folha reservada da fila:
 * consulta de cota → leitura VLM → registro {@link VlmCall} → gravação de {@link Reading} →
 * associação de {@link Student} pelo RA → ponto de extensão {@link SheetPostReadingHook} →
 * transição de estado (CA-13.1, CA-13.4, CA-13.5, CA-13.6).
 */
@Service
public class SheetProcessingService {

    private static final Logger log = LoggerFactory.getLogger(SheetProcessingService.class);
    private static final String READING_PROMPT_RESOURCE = "leitura_v2.template.txt";
    private static final String READING_PROMPT_VERSION = "leitura_v2";
    private static final int ESTIMATED_READING_TOKENS = 1600;
    private static final List<Duration> UNAVAILABLE_BACKOFFS = List.of(
            Duration.ofSeconds(30),
            Duration.ofSeconds(90),
            Duration.ofSeconds(240),
            Duration.ofMinutes(10));

    private record ClaimedSheetSnapshot(
            Long id,
            Long classroomId,
            String imageKey,
            String imageMime,
            int previousAttempts
    ) {
    }

    private final AnswerSheetRepository sheetRepository;
    private final ReadingRepository readingRepository;
    private final StudentRepository studentRepository;
    private final ImageStorage imageStorage;
    private final LayoutSpec layoutSpec;
    private final PromptTemplateService promptTemplateService;
    private final ReadingVlmOutputParser readingParser;
    private final VlmProvider vlmProvider;
    private final VlmProperties vlmProperties;
    private final VlmQuotaLimiter quotaLimiter;
    private final VlmCallRecorder vlmCallRecorder;
    private final VlmCostCalculator vlmCostCalculator;
    private final List<SheetPostReadingHook> postReadingHooks;
    private final SheetFeedbackService sheetFeedbackService;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public SheetProcessingService(
            AnswerSheetRepository sheetRepository,
            ReadingRepository readingRepository,
            StudentRepository studentRepository,
            ImageStorage imageStorage,
            LayoutSpec layoutSpec,
            PromptTemplateService promptTemplateService,
            ReadingVlmOutputParser readingParser,
            VlmProvider vlmProvider,
            VlmProperties vlmProperties,
            VlmQuotaLimiter quotaLimiter,
            VlmCallRecorder vlmCallRecorder,
            VlmCostCalculator vlmCostCalculator,
            List<SheetPostReadingHook> postReadingHooks,
            SheetFeedbackService sheetFeedbackService,
            TransactionTemplate transactionTemplate,
            Clock clock) {
        this.sheetRepository = sheetRepository;
        this.readingRepository = readingRepository;
        this.studentRepository = studentRepository;
        this.imageStorage = imageStorage;
        this.layoutSpec = layoutSpec;
        this.promptTemplateService = promptTemplateService;
        this.readingParser = readingParser;
        this.vlmProvider = vlmProvider;
        this.vlmProperties = vlmProperties;
        this.quotaLimiter = quotaLimiter;
        this.vlmCallRecorder = vlmCallRecorder;
        this.vlmCostCalculator = vlmCostCalculator;
        this.postReadingHooks = postReadingHooks == null ? List.of() : List.copyOf(postReadingHooks);
        this.sheetFeedbackService = sheetFeedbackService;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    public void processClaimedSheet(Long sheetId) {
        ClaimedSheetSnapshot snapshot = transactionTemplate.execute(status -> {
            Optional<AnswerSheet> opt = sheetRepository.findByIdWithAssessmentAndClassroom(sheetId);
            if (opt.isEmpty() || opt.get().getStatus() != AnswerSheetStatus.PROCESSING) {
                return null;
            }
            AnswerSheet s = opt.get();
            return new ClaimedSheetSnapshot(
                    s.getId(),
                    s.getAssessment().getClassroom().getId(),
                    s.getImageKey(),
                    s.getImageMime(),
                    s.getAttempts());
        });

        if (snapshot == null) {
            return;
        }

        String readerModel = vlmProperties.getReaderModel();
        Optional<Instant> quotaDelay = quotaLimiter.tryAcquire(readerModel, ESTIMATED_READING_TOKENS);
        if (quotaDelay.isPresent()) {
            Instant resumeAt = quotaDelay.get();
            transactionTemplate.executeWithoutResult(status ->
                    sheetRepository.findById(sheetId).ifPresent(s -> s.deferForQuota(resumeAt)));
            log.info("Folha adiada por limite de cota (sheetId={}, model={}, resumeAt={})",
                    sheetId, readerModel, resumeAt);
            return;
        }

        int attemptNumber = snapshot.previousAttempts() + 1;
        String renderedPrompt = promptTemplateService.renderResource(
                READING_PROMPT_RESOURCE,
                layoutSpec.readingPromptVariables());
        String promptHash = PromptTemplateService.sha256Hex16(renderedPrompt);

        Map<String, Object> callParams = new LinkedHashMap<>();
        callParams.put("maxOutputTokens", 4096);
        callParams.put("thinkingLevel", "minimal");
        if (readerModel != null && readerModel.toLowerCase(Locale.ROOT).startsWith("gemini-")) {
            callParams.put("mediaResolution", "media_resolution_high");
        }

        byte[] imageBytes;
        try {
            imageBytes = imageStorage.load(snapshot.imageKey());
        } catch (RuntimeException ex) {
            transactionTemplate.executeWithoutResult(status ->
                    sheetRepository.findById(sheetId).ifPresent(s ->
                            s.markFailed(attemptNumber, "Imagem da folha não pôde ser lida no armazenamento.")));
            return;
        }

        VlmCall call = new VlmCall(
                VlmPurpose.READING,
                sheetId,
                vlmProvider.providerName(),
                readerModel,
                callParams,
                READING_PROMPT_VERSION,
                promptHash,
                attemptNumber,
                clock.instant());

        long startedNanos = System.nanoTime();
        VlmResponse response;
        try {
            response = vlmProvider.generate(new VlmRequest(
                    readerModel,
                    renderedPrompt,
                    imageBytes,
                    snapshot.imageMime(),
                    VlmPurpose.READING));
        } catch (VlmProviderException ex) {
            long latencyMs = (System.nanoTime() - startedNanos) / 1_000_000L;
            call.completeFailure(ex.getHttpStatus(), ex.getOutcome(), ex.getMessage(), latencyMs);
            VlmCall savedFailure = vlmCallRecorder.saveNewTransaction(call);
            handleProviderFailure(sheetId, readerModel, attemptNumber, ex, savedFailure.getId());
            return;
        }

        long latencyMs = (System.nanoTime() - startedNanos) / 1_000_000L;
        quotaLimiter.recordActualTokens(
                readerModel,
                ESTIMATED_READING_TOKENS,
                response.tokensIn(),
                response.tokensOut(),
                response.tokensThinking());

        ReadingVlmOutputParser.ParsedReadingOutput parsed = readingParser.parse(response.text());

        call.completeSuccess(
                response.httpStatus(),
                response.modelVersion(),
                response.responseId(),
                response.text(),
                parsed.jsonValid(),
                latencyMs,
                response.tokensIn(),
                response.tokensOut(),
                response.tokensThinking(),
                vlmCostCalculator.calculateEquivalentUsd(
                        readerModel,
                        response.tokensIn(),
                        response.tokensOut(),
                        response.tokensThinking()));
        VlmCall savedCall = vlmCallRecorder.saveNewTransaction(call);

        transactionTemplate.executeWithoutResult(status -> {
            AnswerSheet sheet = sheetRepository.findByIdWithAssessmentAndClassroom(sheetId).orElse(null);
            if (sheet == null) {
                return;
            }
            Reading reading = new Reading(
                    sheet,
                    savedCall,
                    parsed.jsonValid(),
                    parsed.raRead(),
                    parsed.raFormatValid(),
                    parsed.raConfidence(),
                    clock.instant());
            for (ReadingVlmOutputParser.ParsedAnswerItem ans : parsed.answers()) {
                reading.addAnswer(new ReadingAnswer(
                        reading,
                        ans.questionNumber(),
                        ans.mark(),
                        ans.confidence()));
            }
            Reading savedReading = readingRepository.save(reading);

            Student matchedStudent = null;
            if (parsed.raFormatValid()) {
                matchedStudent = studentRepository
                        .findByClassroomIdAndRa(snapshot.classroomId(), parsed.raRead())
                        .orElse(null);
            }

            sheet.markAwaitingReview(attemptNumber, matchedStudent);
            for (SheetPostReadingHook hook : postReadingHooks) {
                hook.afterReading(sheet, savedReading);
            }
            sheetRepository.flush();
        });

        log.info("Leitura da folha concluída (sheetId={}, vlmCallId={}, jsonValid={}, raValid={})",
                sheetId, savedCall.getId(), parsed.jsonValid(), parsed.raFormatValid());

        if (parsed.jsonValid()) {
            try {
                sheetFeedbackService.generateInitialOrBackgroundFeedback(sheetId);
            } catch (RuntimeException ex) {
                log.error("Erro inesperado ao gerar feedback inicial da folha (sheetId={})", sheetId, ex);
            }
        }
    }

    private void handleProviderFailure(
            Long sheetId,
            String readerModel,
            int attemptNumber,
            VlmProviderException ex,
            Long vlmCallId) {
        Instant now = clock.instant();
        switch (ex.getOutcome()) {
            case UNAVAILABLE, NETWORK -> {
                Duration backoff = backoffForUnavailableAttempt(attemptNumber);
                Instant nextAt = now.plus(backoff);
                transactionTemplate.executeWithoutResult(status ->
                        sheetRepository.findById(sheetId).ifPresent(s ->
                                s.markUnavailable(attemptNumber, nextAt, ex.getMessage())));
                log.info("Folha agendada para nova tentativa por indisponibilidade (sheetId={}, vlmCallId={}, attempt={}, nextAttemptAt={})",
                        sheetId, vlmCallId, attemptNumber, nextAt);
            }
            case QUOTA_DAY -> {
                Instant midnight = quotaLimiter.onQuotaDayExhausted(readerModel);
                transactionTemplate.executeWithoutResult(status ->
                        sheetRepository.findById(sheetId).ifPresent(s ->
                                s.markUnavailable(attemptNumber, midnight, ex.getMessage())));
                log.info("Modelo pausado até a meia-noite do Pacífico por cota diária (sheetId={}, vlmCallId={}, model={}, resumeAt={})",
                        sheetId, vlmCallId, readerModel, midnight);
            }
            case RATE_LIMITED -> {
                Instant resumeAt = quotaLimiter.onRateLimited(readerModel, ex.getRetryDelay());
                transactionTemplate.executeWithoutResult(status ->
                        sheetRepository.findById(sheetId).ifPresent(s ->
                                s.markUnavailable(attemptNumber, resumeAt, ex.getMessage())));
                log.info("Modelo pausado por limite de taxa 429 (sheetId={}, vlmCallId={}, resumeAt={})",
                        sheetId, vlmCallId, resumeAt);
            }
            case CONFIG_ERROR, OK -> {
                transactionTemplate.executeWithoutResult(status ->
                        sheetRepository.findById(sheetId).ifPresent(s ->
                                s.markFailed(attemptNumber, ex.getMessage())));
                log.warn("Folha marcada como FAILED por erro não transitório (sheetId={}, vlmCallId={}, httpStatus={})",
                        sheetId, vlmCallId, ex.getHttpStatus());
            }
        }
    }

    public static Duration backoffForUnavailableAttempt(int attemptNumber) {
        int idx = Math.min(Math.max(0, attemptNumber - 1), UNAVAILABLE_BACKOFFS.size() - 1);
        return UNAVAILABLE_BACKOFFS.get(idx);
    }
}
