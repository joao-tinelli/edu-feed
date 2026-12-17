package br.edu.utfpr.edufeed.feedback.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.edu.utfpr.edufeed.assessment.domain.Question;
import br.edu.utfpr.edufeed.assessment.repository.QuestionRepository;
import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import br.edu.utfpr.edufeed.feedback.domain.FeedbackSource;
import br.edu.utfpr.edufeed.feedback.domain.FeedbackTone;
import br.edu.utfpr.edufeed.feedback.domain.QuestionFeedback;
import br.edu.utfpr.edufeed.feedback.repository.QuestionFeedbackRepository;
import br.edu.utfpr.edufeed.feedback.service.FeedbackCoherenceChecker.CoherenceCheckResult;
import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.reading.service.ScoreCalculator;
import br.edu.utfpr.edufeed.review.domain.ReviewFlag;
import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;
import br.edu.utfpr.edufeed.review.repository.ReviewFlagRepository;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus;
import br.edu.utfpr.edufeed.sheet.domain.SheetAnswer;
import br.edu.utfpr.edufeed.sheet.repository.AnswerSheetRepository;
import br.edu.utfpr.edufeed.sheet.repository.SheetAnswerRepository;
import br.edu.utfpr.edufeed.vlm.domain.VlmCall;
import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;
import br.edu.utfpr.edufeed.vlm.service.FeedbackVlmOutputParser;
import br.edu.utfpr.edufeed.vlm.service.FeedbackVlmOutputParser.ParsedFeedbackItem;
import br.edu.utfpr.edufeed.vlm.service.FeedbackVlmOutputParser.ParsedFeedbackOutput;
import br.edu.utfpr.edufeed.vlm.service.PromptTemplateService;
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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Orquestra a geração, validação de coerência, retentativas (até 2 novas tentativas em JSON inválido
 * e retentativa em segundo plano em indisponibilidade), marcação {@code stale} e regeneração dos
 * 10 parágrafos de feedback pedagógico por folha (Spec 15, RF12).
 */
@Service
public class SheetFeedbackService {

    private static final Logger log = LoggerFactory.getLogger(SheetFeedbackService.class);
    public static final int MAX_INVALID_JSON_ATTEMPTS = 3;
    public static final int MAX_BACKGROUND_INVALID_JSON_ROUNDS = 3;
    private static final int ESTIMATED_FEEDBACK_TOKENS = 2200;
    private static final List<Duration> UNAVAILABLE_BACKOFFS = List.of(
            Duration.ofSeconds(30),
            Duration.ofSeconds(90),
            Duration.ofSeconds(240),
            Duration.ofMinutes(10));

    public record FeedbackGenerationOutcome(
            boolean succeeded,
            Long vlmCallId,
            String errorMessage
    ) {
        public static FeedbackGenerationOutcome success(Long vlmCallId) {
            return new FeedbackGenerationOutcome(true, vlmCallId, null);
        }

        public static FeedbackGenerationOutcome deferredOrFailed(String errorMessage) {
            return new FeedbackGenerationOutcome(false, null, errorMessage);
        }
    }

    private record FeedbackPromptSnapshot(
            Long sheetId,
            String renderedPrompt,
            String promptHash,
            int previousRounds
    ) {
    }

    private final AnswerSheetRepository sheetRepository;
    private final SheetAnswerRepository sheetAnswerRepository;
    private final QuestionRepository questionRepository;
    private final QuestionFeedbackRepository questionFeedbackRepository;
    private final ReviewFlagRepository reviewFlagRepository;
    private final FeedbackPromptRenderer promptRenderer;
    private final FeedbackVlmOutputParser feedbackParser;
    private final FeedbackCoherenceChecker coherenceChecker;
    private final ScoreCalculator scoreCalculator;
    private final LayoutSpec layoutSpec;
    private final VlmProvider vlmProvider;
    private final VlmProperties vlmProperties;
    private final VlmQuotaLimiter quotaLimiter;
    private final VlmCallRecorder vlmCallRecorder;
    private final VlmCostCalculator vlmCostCalculator;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public SheetFeedbackService(
            AnswerSheetRepository sheetRepository,
            SheetAnswerRepository sheetAnswerRepository,
            QuestionRepository questionRepository,
            QuestionFeedbackRepository questionFeedbackRepository,
            ReviewFlagRepository reviewFlagRepository,
            FeedbackPromptRenderer promptRenderer,
            FeedbackVlmOutputParser feedbackParser,
            FeedbackCoherenceChecker coherenceChecker,
            ScoreCalculator scoreCalculator,
            LayoutSpec layoutSpec,
            VlmProvider vlmProvider,
            VlmProperties vlmProperties,
            VlmQuotaLimiter quotaLimiter,
            VlmCallRecorder vlmCallRecorder,
            VlmCostCalculator vlmCostCalculator,
            TransactionTemplate transactionTemplate,
            Clock clock) {
        this.sheetRepository = sheetRepository;
        this.sheetAnswerRepository = sheetAnswerRepository;
        this.questionRepository = questionRepository;
        this.questionFeedbackRepository = questionFeedbackRepository;
        this.reviewFlagRepository = reviewFlagRepository;
        this.promptRenderer = promptRenderer;
        this.feedbackParser = feedbackParser;
        this.coherenceChecker = coherenceChecker;
        this.scoreCalculator = scoreCalculator;
        this.layoutSpec = layoutSpec;
        this.vlmProvider = vlmProvider;
        this.vlmProperties = vlmProperties;
        this.quotaLimiter = quotaLimiter;
        this.vlmCallRecorder = vlmCallRecorder;
        this.vlmCostCalculator = vlmCostCalculator;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    public FeedbackGenerationOutcome generateInitialOrBackgroundFeedback(Long sheetId) {
        return executeFeedbackGeneration(sheetId, false);
    }

    public FeedbackGenerationOutcome regenerateFeedback(Long sheetId, boolean replaceTeacherEdits) {
        return executeFeedbackGeneration(sheetId, replaceTeacherEdits);
    }

    private FeedbackGenerationOutcome executeFeedbackGeneration(Long sheetId, boolean replaceTeacherEdits) {
        FeedbackPromptSnapshot snapshot = transactionTemplate.execute(status -> {
            Optional<AnswerSheet> sheetOpt = sheetRepository.findByIdWithAssessmentAndClassroom(sheetId);
            if (sheetOpt.isEmpty()) {
                return null;
            }
            AnswerSheet sheet = sheetOpt.get();
            if (sheet.getStatus() == AnswerSheetStatus.PUBLISHED) {
                return null;
            }
            List<SheetAnswer> answers = sheetAnswerRepository.findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId);
            if (answers.size() != layoutSpec.questionCount()) {
                return null;
            }
            List<Question> questions = questionRepository.findAllByAssessmentIdWithOptions(
                    sheet.getAssessment().getId());
            if (questions.size() != layoutSpec.questionCount()) {
                return null;
            }
            Map<Integer, Mark> marksByQuestion = answers.stream()
                    .collect(Collectors.toMap(SheetAnswer::getQuestionNumber, SheetAnswer::getMark));
            String rendered = promptRenderer.renderPrompt(questions, marksByQuestion);
            String hash = PromptTemplateService.sha256Hex16(rendered);
            return new FeedbackPromptSnapshot(sheetId, rendered, hash, sheet.getFeedbackAttempts());
        });

        if (snapshot == null) {
            return FeedbackGenerationOutcome.deferredOrFailed("Folha não está apta para geração de feedback.");
        }

        String feedbackModel = vlmProperties.getFeedbackModel();
        Map<String, Object> callParams = new LinkedHashMap<>();
        callParams.put("maxOutputTokens", 4096);
        callParams.put("thinkingLevel", "minimal");
        if (feedbackModel != null && feedbackModel.toLowerCase(Locale.ROOT).startsWith("gemini-")) {
            callParams.put("mediaResolution", "media_resolution_high");
        }

        for (int jsonTry = 1; jsonTry <= MAX_INVALID_JSON_ATTEMPTS; jsonTry++) {
            Optional<Instant> quotaDelay = quotaLimiter.tryAcquire(feedbackModel, ESTIMATED_FEEDBACK_TOKENS);
            if (quotaDelay.isPresent()) {
                Instant resumeAt = quotaDelay.get();
                transactionTemplate.executeWithoutResult(status ->
                        sheetRepository.findById(sheetId).ifPresent(s -> {
                            s.scheduleFeedbackRetry(snapshot.previousRounds(), resumeAt);
                            ensureSheetLevelFeedbackPendingFlag(s, clock.instant());
                        }));
                log.info("Geração de feedback adiada por cota (sheetId={}, model={}, resumeAt={})",
                        sheetId, feedbackModel, resumeAt);
                return FeedbackGenerationOutcome.deferredOrFailed("Limite de cota atingido para o modelo de feedback.");
            }

            int attemptNumber = snapshot.previousRounds() * MAX_INVALID_JSON_ATTEMPTS + jsonTry;
            VlmCall call = new VlmCall(
                    VlmPurpose.FEEDBACK,
                    sheetId,
                    vlmProvider.providerName(),
                    feedbackModel,
                    callParams,
                    FeedbackPromptRenderer.FEEDBACK_PROMPT_VERSION,
                    snapshot.promptHash(),
                    attemptNumber,
                    clock.instant());

            long startedNanos = System.nanoTime();
            VlmResponse response;
            try {
                response = vlmProvider.generate(new VlmRequest(
                        feedbackModel,
                        snapshot.renderedPrompt(),
                        null,
                        null,
                        VlmPurpose.FEEDBACK));
            } catch (VlmProviderException ex) {
                long latencyMs = (System.nanoTime() - startedNanos) / 1_000_000L;
                call.completeFailure(ex.getHttpStatus(), ex.getOutcome(), ex.getMessage(), latencyMs);
                VlmCall savedFailure = vlmCallRecorder.saveNewTransaction(call);
                handleFeedbackProviderFailure(
                        sheetId,
                        feedbackModel,
                        snapshot.previousRounds() + 1,
                        ex,
                        savedFailure.getId());
                return FeedbackGenerationOutcome.deferredOrFailed(ex.getMessage());
            }

            long latencyMs = (System.nanoTime() - startedNanos) / 1_000_000L;
            quotaLimiter.recordActualTokens(
                    feedbackModel,
                    ESTIMATED_FEEDBACK_TOKENS,
                    response.tokensIn(),
                    response.tokensOut(),
                    response.tokensThinking());

            ParsedFeedbackOutput parsed = feedbackParser.parse(response.text());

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
                            feedbackModel,
                            response.tokensIn(),
                            response.tokensOut(),
                            response.tokensThinking()));
            VlmCall savedCall = vlmCallRecorder.saveNewTransaction(call);

            if (parsed.jsonValid()) {
                persistValidFeedback(
                        sheetId,
                        snapshot.previousRounds() + 1,
                        parsed.items(),
                        savedCall,
                        replaceTeacherEdits);
                log.info("Feedback pedagógico gerado com sucesso (sheetId={}, vlmCallId={}, try={})",
                        sheetId, savedCall.getId(), jsonTry);
                return FeedbackGenerationOutcome.success(savedCall.getId());
            }

            log.warn("Feedback com JSON inválido na tentativa {}/{} (sheetId={}, vlmCallId={})",
                    jsonTry, MAX_INVALID_JSON_ATTEMPTS, sheetId, savedCall.getId());
        }

        int nextRound = snapshot.previousRounds() + 1;
        Instant now = clock.instant();
        transactionTemplate.executeWithoutResult(status ->
                sheetRepository.findById(sheetId).ifPresent(sheet -> {
                    ensureSheetLevelFeedbackPendingFlag(sheet, now);
                    if (nextRound < MAX_BACKGROUND_INVALID_JSON_ROUNDS) {
                        Instant retryAt = now.plus(backoffForAttempt(nextRound));
                        sheet.scheduleFeedbackRetry(nextRound, retryAt);
                    } else {
                        sheet.completeFeedbackGeneration(nextRound);
                    }
                }));
        return FeedbackGenerationOutcome.deferredOrFailed(
                "O modelo não retornou JSON válido para o feedback após " + MAX_INVALID_JSON_ATTEMPTS + " tentativas.");
    }

    private void persistValidFeedback(
            Long sheetId,
            int completedRound,
            List<ParsedFeedbackItem> items,
            VlmCall savedCall,
            boolean replaceTeacherEdits) {
        transactionTemplate.executeWithoutResult(status -> {
            AnswerSheet sheet = sheetRepository.findByIdWithAssessmentAndClassroom(sheetId).orElse(null);
            if (sheet == null) {
                return;
            }
            Instant now = clock.instant();
            sheet.completeFeedbackGeneration(completedRound);

            Map<Integer, Mark> currentMarks = sheetAnswerRepository
                    .findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId)
                    .stream()
                    .collect(Collectors.toMap(SheetAnswer::getQuestionNumber, SheetAnswer::getMark));
            Map<Integer, String> correctByQuestion = questionRepository
                    .findAllByAssessmentIdOrderByNumberAsc(sheet.getAssessment().getId())
                    .stream()
                    .collect(Collectors.toMap(Question::getNumber, Question::getCorrectOption));

            Map<Integer, QuestionFeedback> existingByQuestion = questionFeedbackRepository
                    .findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId)
                    .stream()
                    .collect(Collectors.toMap(QuestionFeedback::getQuestionNumber, Function.identity()));

            removeSheetLevelFeedbackPendingFlag(sheetId);

            Map<Integer, ReviewFlag> existingQuestionPendingFlags = new HashMap<>();
            for (ReviewFlag flag : reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId)) {
                if (flag.getType() == ReviewFlagType.FEEDBACK_PENDING && flag.getQuestionNumber() != null) {
                    existingQuestionPendingFlags.put(flag.getQuestionNumber(), flag);
                }
            }

            for (ParsedFeedbackItem item : items) {
                int qNum = item.questionNumber();
                QuestionFeedback existing = existingByQuestion.get(qNum);

                if (existing != null && existing.getSource() == FeedbackSource.TEACHER && !replaceTeacherEdits) {
                    continue;
                }

                if (existing != null) {
                    existing.replaceFromLlm(item.paragraph(), savedCall, FeedbackTone.DEFAULT, now);
                } else {
                    questionFeedbackRepository.save(QuestionFeedback.fromLlm(
                            sheet,
                            qNum,
                            item.paragraph(),
                            savedCall,
                            FeedbackTone.DEFAULT,
                            now));
                }

                Mark referenceMark = currentMarks.getOrDefault(qNum, Mark.ILLEGIBLE);
                String correctOption = correctByQuestion.get(qNum);
                CoherenceCheckResult check = coherenceChecker.checkItem(item, referenceMark, correctOption);

                ReviewFlag existingFlag = existingQuestionPendingFlags.get(qNum);
                if (!check.coherent()) {
                    if (existingFlag != null) {
                        existingFlag.setResolved(false);
                    } else {
                        reviewFlagRepository.save(new ReviewFlag(sheet, ReviewFlagType.FEEDBACK_PENDING, qNum, now));
                    }
                } else if (existingFlag != null) {
                    reviewFlagRepository.delete(existingFlag);
                }
            }

            questionFeedbackRepository.flush();
            reviewFlagRepository.flush();
            sheetRepository.flush();
        });
    }

    private void handleFeedbackProviderFailure(
            Long sheetId,
            String feedbackModel,
            int roundNumber,
            VlmProviderException ex,
            Long vlmCallId) {
        Instant now = clock.instant();
        switch (ex.getOutcome()) {
            case UNAVAILABLE, NETWORK -> {
                Instant nextAt = now.plus(backoffForAttempt(roundNumber));
                transactionTemplate.executeWithoutResult(status ->
                        sheetRepository.findById(sheetId).ifPresent(s -> {
                            s.scheduleFeedbackRetry(roundNumber, nextAt);
                            ensureSheetLevelFeedbackPendingFlag(s, now);
                        }));
                log.info("Feedback agendado em segundo plano por indisponibilidade (sheetId={}, vlmCallId={}, nextAttemptAt={})",
                        sheetId, vlmCallId, nextAt);
            }
            case QUOTA_DAY -> {
                Instant midnight = quotaLimiter.onQuotaDayExhausted(feedbackModel);
                transactionTemplate.executeWithoutResult(status ->
                        sheetRepository.findById(sheetId).ifPresent(s -> {
                            s.scheduleFeedbackRetry(roundNumber, midnight);
                            ensureSheetLevelFeedbackPendingFlag(s, now);
                        }));
                log.info("Feedback adiado até meia-noite do Pacífico por 429 PerDay (sheetId={}, vlmCallId={}, resumeAt={})",
                        sheetId, vlmCallId, midnight);
            }
            case RATE_LIMITED -> {
                Instant resumeAt = quotaLimiter.onRateLimited(feedbackModel, ex.getRetryDelay());
                transactionTemplate.executeWithoutResult(status ->
                        sheetRepository.findById(sheetId).ifPresent(s -> {
                            s.scheduleFeedbackRetry(roundNumber, resumeAt);
                            ensureSheetLevelFeedbackPendingFlag(s, now);
                        }));
                log.info("Feedback adiado por limite de taxa 429 (sheetId={}, vlmCallId={}, resumeAt={})",
                        sheetId, vlmCallId, resumeAt);
            }
            case CONFIG_ERROR, OK -> {
                transactionTemplate.executeWithoutResult(status ->
                        sheetRepository.findById(sheetId).ifPresent(s -> {
                            s.completeFeedbackGeneration(roundNumber);
                            ensureSheetLevelFeedbackPendingFlag(s, now);
                        }));
                log.warn("Falha não transitória na geração de feedback; marcada com FEEDBACK_PENDING (sheetId={}, vlmCallId={})",
                        sheetId, vlmCallId);
            }
        }
    }

    /**
     * Atualiza a marcação vigente de uma questão pelo professor, recalcula a nota da folha e
     * marca o parágrafo de feedback correspondente como {@code stale=true} quando a marcação muda (CA-15.6).
     */
    @Transactional
    public void applyTeacherMarkChange(Long sheetId, int questionNumber, Mark newMark, AppUser teacher) {
        AnswerSheet sheet = sheetRepository.findByIdWithAssessmentAndClassroom(sheetId)
                .orElseThrow(() -> new IllegalArgumentException("Folha não encontrada: " + sheetId));
        Instant now = clock.instant();

        List<SheetAnswer> allAnswers = sheetAnswerRepository.findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId);
        SheetAnswer target = allAnswers.stream()
                .filter(a -> a.getQuestionNumber() == questionNumber)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Resposta da questão " + questionNumber + " não encontrada na folha " + sheetId));

        boolean markChanged = target.getMark() != newMark;
        target.updateFromTeacher(newMark, teacher, now);

        List<Question> questions = questionRepository.findAllByAssessmentIdOrderByNumberAsc(
                sheet.getAssessment().getId());
        sheet.setScore(scoreCalculator.calculateScore(questions, allAnswers));

        if (markChanged) {
            questionFeedbackRepository.findByAnswerSheetIdAndQuestionNumber(sheetId, questionNumber)
                    .ifPresent(qf -> qf.markStale(now));
        }

        sheetAnswerRepository.flush();
        questionFeedbackRepository.flush();
        sheetRepository.flush();
    }

    /**
     * Grava ou substitui manualmente o parágrafo de uma questão pelo professor ({@code source=TEACHER}, {@code stale=false}),
     * removendo eventual sinal {@code FEEDBACK_PENDING} daquela questão (CA-15.6).
     */
    @Transactional
    public QuestionFeedback saveTeacherParagraph(Long sheetId, int questionNumber, String paragraph) {
        AnswerSheet sheet = sheetRepository.findById(sheetId)
                .orElseThrow(() -> new IllegalArgumentException("Folha não encontrada: " + sheetId));
        Instant now = clock.instant();
        String trimmed = paragraph == null ? "" : paragraph.trim();

        QuestionFeedback saved = questionFeedbackRepository
                .findByAnswerSheetIdAndQuestionNumber(sheetId, questionNumber)
                .map(existing -> {
                    existing.updateFromTeacher(trimmed, now);
                    return existing;
                })
                .orElseGet(() -> questionFeedbackRepository.save(
                        QuestionFeedback.fromTeacher(sheet, questionNumber, trimmed, now)));

        reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId).stream()
                .filter(f -> f.getType() == ReviewFlagType.FEEDBACK_PENDING
                        && Integer.valueOf(questionNumber).equals(f.getQuestionNumber()))
                .forEach(f -> f.setResolved(true));

        questionFeedbackRepository.flush();

        List<QuestionFeedback> allFeedbacks = questionFeedbackRepository
                .findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId);
        if (allFeedbacks.size() == layoutSpec.questionCount()
                && allFeedbacks.stream().noneMatch(QuestionFeedback::isStale)) {
            sheet.clearFeedbackRetrySchedule();
            reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId).stream()
                    .filter(f -> f.getType() == ReviewFlagType.FEEDBACK_PENDING && f.getQuestionNumber() == null)
                    .forEach(f -> f.setResolved(true));
        }

        reviewFlagRepository.flush();
        return saved;
    }

    private void ensureSheetLevelFeedbackPendingFlag(AnswerSheet sheet, Instant now) {
        boolean exists = reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheet.getId()).stream()
                .anyMatch(f -> f.getType() == ReviewFlagType.FEEDBACK_PENDING && f.getQuestionNumber() == null);
        if (!exists) {
            reviewFlagRepository.save(new ReviewFlag(sheet, ReviewFlagType.FEEDBACK_PENDING, null, now));
            reviewFlagRepository.flush();
        }
    }

    private void removeSheetLevelFeedbackPendingFlag(Long sheetId) {
        reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId).stream()
                .filter(f -> f.getType() == ReviewFlagType.FEEDBACK_PENDING && f.getQuestionNumber() == null)
                .forEach(reviewFlagRepository::delete);
    }

    static Duration backoffForAttempt(int roundNumber) {
        int idx = Math.min(Math.max(0, roundNumber - 1), UNAVAILABLE_BACKOFFS.size() - 1);
        return UNAVAILABLE_BACKOFFS.get(idx);
    }
}
