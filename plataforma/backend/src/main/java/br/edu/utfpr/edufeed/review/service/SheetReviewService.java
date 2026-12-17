package br.edu.utfpr.edufeed.review.service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.edu.utfpr.edufeed.assessment.domain.Assessment;
import br.edu.utfpr.edufeed.assessment.domain.Question;
import br.edu.utfpr.edufeed.assessment.repository.AssessmentRepository;
import br.edu.utfpr.edufeed.assessment.repository.QuestionRepository;
import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.repository.AppUserRepository;
import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import br.edu.utfpr.edufeed.classroom.domain.Student;
import br.edu.utfpr.edufeed.classroom.repository.StudentRepository;
import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import br.edu.utfpr.edufeed.common.web.ApiException;
import br.edu.utfpr.edufeed.feedback.domain.QuestionFeedback;
import br.edu.utfpr.edufeed.feedback.repository.QuestionFeedbackRepository;
import br.edu.utfpr.edufeed.feedback.service.DeterministicFeedbackBuilder;
import br.edu.utfpr.edufeed.feedback.service.SheetFeedbackService;
import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.reading.domain.Reading;
import br.edu.utfpr.edufeed.reading.domain.ReadingAnswer;
import br.edu.utfpr.edufeed.reading.repository.ReadingRepository;
import br.edu.utfpr.edufeed.reading.service.ScoreCalculator;
import br.edu.utfpr.edufeed.reading.service.SheetReadingConsolidationService;
import br.edu.utfpr.edufeed.review.domain.ReviewFlag;
import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;
import br.edu.utfpr.edufeed.review.repository.ReviewFlagRepository;
import br.edu.utfpr.edufeed.review.web.AnswerSheetDetailDto;
import br.edu.utfpr.edufeed.review.web.PublishSheetsRequest;
import br.edu.utfpr.edufeed.review.web.PublishSheetsResultDto;
import br.edu.utfpr.edufeed.review.web.QuestionFeedbackDto;
import br.edu.utfpr.edufeed.review.web.ReviewFlagDto;
import br.edu.utfpr.edufeed.review.web.SheetQuestionReviewDto;
import br.edu.utfpr.edufeed.review.web.SheetReadingDto;
import br.edu.utfpr.edufeed.review.web.SkippedPublishSheetDto;
import br.edu.utfpr.edufeed.review.web.UpdateQuestionFeedbackRequest;
import br.edu.utfpr.edufeed.review.web.UpdateSheetAnswersRequest;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSource;
import br.edu.utfpr.edufeed.sheet.domain.SheetAnswer;
import br.edu.utfpr.edufeed.sheet.repository.AnswerSheetRepository;
import br.edu.utfpr.edufeed.sheet.repository.SheetAnswerRepository;
import br.edu.utfpr.edufeed.sheet.service.SheetUploadService;
import br.edu.utfpr.edufeed.sheet.web.AnswerSheetSummaryDto;
import br.edu.utfpr.edufeed.storage.ImageStorage;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Regras de negócio de revisão docente e publicação de folhas de respostas (Spec 16, RF14, RF15).
 * Garante na camada de serviço que nenhuma folha seja revisada com pendências nem publicada sem revisão.
 */
@Service
public class SheetReviewService {

    private static final Set<AnswerSheetStatus> EDITABLE_REVIEW_STATUSES = EnumSet.of(
            AnswerSheetStatus.AWAITING_REVIEW,
            AnswerSheetStatus.REVIEWED);

    public record SheetImageResource(byte[] bytes, String mimeType, String filename) {
    }

    private final AnswerSheetRepository sheetRepository;
    private final AssessmentRepository assessmentRepository;
    private final AppUserRepository userRepository;
    private final StudentRepository studentRepository;
    private final QuestionRepository questionRepository;
    private final ReadingRepository readingRepository;
    private final SheetAnswerRepository sheetAnswerRepository;
    private final QuestionFeedbackRepository questionFeedbackRepository;
    private final ReviewFlagRepository reviewFlagRepository;
    private final DeterministicFeedbackBuilder deterministicFeedbackBuilder;
    private final SheetFeedbackService sheetFeedbackService;
    private final SheetReadingConsolidationService consolidationService;
    private final ScoreCalculator scoreCalculator;
    private final SheetUploadService sheetUploadService;
    private final ImageStorage imageStorage;
    private final LayoutSpec layoutSpec;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public SheetReviewService(
            AnswerSheetRepository sheetRepository,
            AssessmentRepository assessmentRepository,
            AppUserRepository userRepository,
            StudentRepository studentRepository,
            QuestionRepository questionRepository,
            ReadingRepository readingRepository,
            SheetAnswerRepository sheetAnswerRepository,
            QuestionFeedbackRepository questionFeedbackRepository,
            ReviewFlagRepository reviewFlagRepository,
            DeterministicFeedbackBuilder deterministicFeedbackBuilder,
            SheetFeedbackService sheetFeedbackService,
            SheetReadingConsolidationService consolidationService,
            ScoreCalculator scoreCalculator,
            SheetUploadService sheetUploadService,
            ImageStorage imageStorage,
            LayoutSpec layoutSpec,
            TransactionTemplate transactionTemplate,
            Clock clock) {
        this.sheetRepository = sheetRepository;
        this.assessmentRepository = assessmentRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.questionRepository = questionRepository;
        this.readingRepository = readingRepository;
        this.sheetAnswerRepository = sheetAnswerRepository;
        this.questionFeedbackRepository = questionFeedbackRepository;
        this.reviewFlagRepository = reviewFlagRepository;
        this.deterministicFeedbackBuilder = deterministicFeedbackBuilder;
        this.sheetFeedbackService = sheetFeedbackService;
        this.consolidationService = consolidationService;
        this.scoreCalculator = scoreCalculator;
        this.sheetUploadService = sheetUploadService;
        this.imageStorage = imageStorage;
        this.layoutSpec = layoutSpec;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AnswerSheetDetailDto getSheetDetail(Long teacherId, Long sheetId) {
        AnswerSheet sheet = sheetRepository.findByIdAndTeacherId(sheetId, teacherId)
                .orElseThrow(SheetReviewService::sheetNotFound);
        return buildDetailDto(teacherId, sheet);
    }

    @Transactional(readOnly = true)
    public SheetImageResource loadSheetImage(Long teacherId, Long sheetId) {
        AnswerSheet sheet = sheetRepository.findByIdAndTeacherId(sheetId, teacherId)
                .orElseThrow(SheetReviewService::sheetNotFound);
        byte[] bytes;
        try {
            bytes = imageStorage.load(sheet.getImageKey());
        } catch (RuntimeException ex) {
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    "SHEET_IMAGE_NOT_FOUND",
                    "Imagem não encontrada",
                    "O arquivo de imagem desta folha não foi encontrado no armazenamento.");
        }
        return new SheetImageResource(bytes, sheet.getImageMime(), sheet.getOriginalFilename());
    }

    @Transactional
    public AnswerSheetDetailDto updateAnswers(Long teacherId, Long sheetId, UpdateSheetAnswersRequest request) {
        if (request == null
                || (request.studentId() == null && (request.answers() == null || request.answers().isEmpty()))) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "EMPTY_REVIEW_UPDATE",
                    "Nenhuma alteração informada",
                    "Informe o aluno a associar ou pelo menos uma marcação para atualizar.");
        }

        AnswerSheet sheet = sheetRepository.findByIdAndTeacherIdForUpdate(sheetId, teacherId)
                .orElseThrow(SheetReviewService::sheetNotFound);
        ensureEditableForReview(sheet);

        AppUser teacher = loadTeacherOrThrow(teacherId);
        Instant now = clock.instant();
        Long assessmentId = sheet.getAssessment().getId();
        Long classroomId = sheet.getAssessment().getClassroom().getId();

        sheet.revertReviewedToAwaitingReview();

        if (request.studentId() != null) {
            Student student = studentRepository.findById(request.studentId())
                    .filter(st -> st.getClassroom().getId().equals(classroomId))
                    .orElseThrow(() -> new ApiException(
                            HttpStatus.BAD_REQUEST,
                            "STUDENT_NOT_IN_CLASSROOM",
                            "Aluno inválido para esta turma",
                            "O aluno selecionado não pertence à turma desta avaliação."));

            sheet.assignReviewedStudent(student);
            sheetRepository.flush();

            for (ReviewFlag flag : reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId)) {
                if (flag.getQuestionNumber() == null
                        && (flag.getType() == ReviewFlagType.RA_INVALID
                        || flag.getType() == ReviewFlagType.RA_NOT_FOUND)) {
                    flag.setResolved(true);
                }
            }
            reviewFlagRepository.flush();
            consolidationService.reconcileAssessmentDuplicateFlags(assessmentId, now);
        }

        if (request.answers() != null && !request.answers().isEmpty()) {
            Set<Integer> seenQuestions = new HashSet<>();
            for (UpdateSheetAnswersRequest.QuestionMarkInput input : request.answers()) {
                if (!seenQuestions.add(input.questionNumber())) {
                    throw new ApiException(
                            HttpStatus.BAD_REQUEST,
                            "DUPLICATE_QUESTION_IN_REQUEST",
                            "Questão repetida na requisição",
                            "A questão " + input.questionNumber() + " foi enviada mais de uma vez.");
                }
            }

            List<SheetAnswer> allAnswers = sheetAnswerRepository.findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId);
            Map<Integer, SheetAnswer> answerByNumber = allAnswers.stream()
                    .collect(Collectors.toMap(SheetAnswer::getQuestionNumber, Function.identity()));

            for (UpdateSheetAnswersRequest.QuestionMarkInput input : request.answers()) {
                int qNum = input.questionNumber();
                Mark newMark = input.mark();
                SheetAnswer target = answerByNumber.get(qNum);
                if (target == null) {
                    target = sheetAnswerRepository.save(
                            new SheetAnswer(sheet, qNum, newMark, AnswerSource.TEACHER, teacher, now));
                    allAnswers.add(target);
                    questionFeedbackRepository.findByAnswerSheetIdAndQuestionNumber(sheetId, qNum)
                            .ifPresent(qf -> qf.markStale(now));
                } else {
                    boolean changed = target.getMark() != newMark;
                    target.updateFromTeacher(newMark, teacher, now);
                    if (changed) {
                        questionFeedbackRepository.findByAnswerSheetIdAndQuestionNumber(sheetId, qNum)
                                .ifPresent(qf -> qf.markStale(now));
                    }
                }
            }

            List<Question> questions = questionRepository.findAllByAssessmentIdOrderByNumberAsc(assessmentId);
            sheet.setScore(scoreCalculator.calculateScore(questions, allAnswers));
            sheetAnswerRepository.flush();
            questionFeedbackRepository.flush();
        }

        sheetRepository.flush();
        return buildDetailDto(teacherId, sheet);
    }

    @Transactional
    public AnswerSheetDetailDto updateQuestionFeedback(
            Long teacherId,
            Long sheetId,
            int questionNumber,
            UpdateQuestionFeedbackRequest request) {
        if (questionNumber < 1 || questionNumber > layoutSpec.questionCount()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_QUESTION_NUMBER",
                    "Número de questão inválido",
                    "O número da questão deve estar entre 1 e " + layoutSpec.questionCount() + ".");
        }

        AnswerSheet sheet = sheetRepository.findByIdAndTeacherIdForUpdate(sheetId, teacherId)
                .orElseThrow(SheetReviewService::sheetNotFound);
        ensureEditableForReview(sheet);

        sheet.revertReviewedToAwaitingReview();
        sheetFeedbackService.saveTeacherParagraph(sheetId, questionNumber, request.paragraph());
        sheetRepository.flush();

        return buildDetailDto(teacherId, sheet);
    }

    public AnswerSheetDetailDto regenerateFeedback(
            Long teacherId,
            Long sheetId,
            boolean replaceTeacherEdits) {
        transactionTemplate.executeWithoutResult(status -> {
            AnswerSheet sheet = sheetRepository.findByIdAndTeacherIdForUpdate(sheetId, teacherId)
                    .orElseThrow(SheetReviewService::sheetNotFound);
            ensureEditableForReview(sheet);
            sheet.revertReviewedToAwaitingReview();
            sheetRepository.flush();
        });

        SheetFeedbackService.FeedbackGenerationOutcome outcome =
                sheetFeedbackService.regenerateFeedback(sheetId, replaceTeacherEdits);
        if (!outcome.succeeded()) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "FEEDBACK_REGENERATION_FAILED",
                    "Não foi possível regenerar o feedback agora",
                    outcome.errorMessage() != null
                            ? outcome.errorMessage()
                            : "O provedor de linguagem está temporariamente indisponível. Tente novamente em instantes.");
        }

        return transactionTemplate.execute(status -> {
            AnswerSheet sheet = sheetRepository.findByIdAndTeacherId(sheetId, teacherId)
                    .orElseThrow(SheetReviewService::sheetNotFound);
            return buildDetailDto(teacherId, sheet);
        });
    }

    @Transactional
    public AnswerSheetDetailDto markReviewed(Long teacherId, Long sheetId) {
        AnswerSheet sheet = sheetRepository.findByIdAndTeacherIdForUpdate(sheetId, teacherId)
                .orElseThrow(SheetReviewService::sheetNotFound);
        ensureEditableForReview(sheet);

        List<ReviewFlag> flags = reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId);
        Map<Integer, QuestionFeedback> feedbackByQuestion = questionFeedbackRepository
                .findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId)
                .stream()
                .collect(Collectors.toMap(QuestionFeedback::getQuestionNumber, Function.identity()));

        List<String> blockers = computeReviewBlockers(sheet, flags, feedbackByQuestion);
        if (!blockers.isEmpty()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "SHEET_REVIEW_INCOMPLETE",
                    "A folha ainda não pode ser marcada como revisada",
                    "Resolva todas as pendências antes de marcar a folha como revisada: "
                            + String.join(" ", blockers),
                    Map.of("missingItems", blockers));
        }

        for (ReviewFlag flag : flags) {
            if (!flag.isResolved()) {
                flag.setResolved(true);
            }
        }

        AppUser teacher = loadTeacherOrThrow(teacherId);
        sheet.markReviewed(teacher, sheet.getStudent().getRa(), clock.instant());

        reviewFlagRepository.flush();
        sheetRepository.flush();
        return buildDetailDto(teacherId, sheet);
    }

    @Transactional
    public PublishSheetsResultDto publishReviewedSheets(
            Long teacherId,
            Long assessmentId,
            PublishSheetsRequest request) {
        Assessment assessment = assessmentRepository.findByIdAndTeacherIdForUpdate(assessmentId, teacherId)
                .orElseThrow(SheetReviewService::assessmentNotFound);

        List<AnswerSheet> allSheets = sheetRepository.findAllByAssessmentIdWithStudentOrderByLatest(assessment.getId());
        Instant now = clock.instant();

        List<Long> requestedIds = (request != null && request.sheetIds() != null && !request.sheetIds().isEmpty())
                ? List.copyOf(new LinkedHashSet<>(request.sheetIds()))
                : null;

        if (requestedIds != null) {
            Map<Long, AnswerSheet> byId = allSheets.stream()
                    .collect(Collectors.toMap(AnswerSheet::getId, Function.identity()));
            List<AnswerSheet> targets = new ArrayList<>(requestedIds.size());
            for (Long reqId : requestedIds) {
                AnswerSheet s = byId.get(reqId);
                if (s == null) {
                    throw sheetNotFound();
                }
                if (s.getStatus() != AnswerSheetStatus.REVIEWED) {
                    throw new ApiException(
                            HttpStatus.CONFLICT,
                            "SHEET_NOT_REVIEWED",
                            "Publicação bloqueada sem revisão",
                            "A folha '" + s.getOriginalFilename()
                                    + "' não está revisada e não pode ser publicada.");
                }
                targets.add(s);
            }

            List<Long> publishedIds = new ArrayList<>(targets.size());
            for (AnswerSheet s : targets) {
                s.publish(now);
                publishedIds.add(s.getId());
            }
            sheetRepository.flush();
            return new PublishSheetsResultDto(publishedIds.size(), 0, List.copyOf(publishedIds), List.of());
        }

        List<Long> publishedIds = new ArrayList<>();
        List<SkippedPublishSheetDto> skipped = new ArrayList<>();

        for (AnswerSheet s : allSheets) {
            if (s.getStatus() == AnswerSheetStatus.REVIEWED) {
                s.publish(now);
                publishedIds.add(s.getId());
            } else if (s.getStatus() != AnswerSheetStatus.PUBLISHED) {
                skipped.add(new SkippedPublishSheetDto(
                        s.getId(),
                        s.getOriginalFilename(),
                        s.getStatus(),
                        skipReasonForStatus(s.getStatus())));
            }
        }

        if (publishedIds.isEmpty()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "NO_REVIEWED_SHEETS_TO_PUBLISH",
                    "Nenhuma folha revisada para publicar",
                    "Nenhuma folha desta avaliação foi revisada pelo professor. Revise as folhas antes de publicar.");
        }

        sheetRepository.flush();
        return new PublishSheetsResultDto(
                publishedIds.size(),
                skipped.size(),
                List.copyOf(publishedIds),
                List.copyOf(skipped));
    }

    @Transactional
    public AnswerSheetDetailDto unpublishSheet(Long teacherId, Long sheetId) {
        AnswerSheet sheet = sheetRepository.findByIdAndTeacherIdForUpdate(sheetId, teacherId)
                .orElseThrow(SheetReviewService::sheetNotFound);

        if (sheet.getStatus() != AnswerSheetStatus.PUBLISHED) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "SHEET_NOT_PUBLISHED",
                    "Folha não está publicada",
                    "Somente folhas publicadas podem ser despublicadas.");
        }

        sheet.unpublish();
        sheetRepository.flush();
        return buildDetailDto(teacherId, sheet);
    }

    private AnswerSheetDetailDto buildDetailDto(Long teacherId, AnswerSheet sheet) {
        Assessment assessment = sheet.getAssessment();
        Classroom classroom = assessment.getClassroom();
        Long sheetId = sheet.getId();

        List<Reading> readings = readingRepository.findAllByAnswerSheetIdWithAnswersOrderByLatest(sheetId);
        Reading latestReading = readings.isEmpty() ? null : readings.getFirst();

        Map<Integer, ReadingAnswer> readingAnswerByQuestion = new HashMap<>();
        if (latestReading != null) {
            for (ReadingAnswer ra : latestReading.getAnswers()) {
                readingAnswerByQuestion.put(ra.getQuestionNumber(), ra);
            }
        }

        Map<Integer, SheetAnswer> currentAnswerByQuestion = sheetAnswerRepository
                .findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId)
                .stream()
                .collect(Collectors.toMap(SheetAnswer::getQuestionNumber, Function.identity()));

        Map<Integer, QuestionFeedback> feedbackByQuestion = questionFeedbackRepository
                .findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheetId)
                .stream()
                .collect(Collectors.toMap(QuestionFeedback::getQuestionNumber, Function.identity()));

        List<ReviewFlag> allFlags = reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId);
        List<ReviewFlagDto> sheetFlags = new ArrayList<>();
        Map<Integer, List<ReviewFlagDto>> flagsByQuestion = new HashMap<>();

        for (ReviewFlag f : allFlags) {
            ReviewFlagDto dto = new ReviewFlagDto(f.getId(), f.getType(), f.getQuestionNumber(), f.isResolved());
            if (f.getQuestionNumber() == null) {
                sheetFlags.add(dto);
            } else {
                flagsByQuestion.computeIfAbsent(f.getQuestionNumber(), k -> new ArrayList<>()).add(dto);
            }
        }

        List<Question> questions = questionRepository.findAllByAssessmentIdWithOptions(assessment.getId());
        List<SheetQuestionReviewDto> questionDtos = new ArrayList<>(questions.size());

        for (Question q : questions) {
            int qNum = q.getNumber();
            ReadingAnswer ra = readingAnswerByQuestion.get(qNum);
            SheetAnswer sa = currentAnswerByQuestion.get(qNum);
            Mark currentMark = sa != null ? sa.getMark() : Mark.ILLEGIBLE;
            AnswerSource source = sa != null ? sa.getSource() : AnswerSource.VLM;
            boolean isCorrect = ScoreCalculator.isOptionLetter(currentMark)
                    && currentMark.name().equals(q.getCorrectOption());

            String deterministicBlock = deterministicFeedbackBuilder.buildQuestionBlock(q, currentMark);

            QuestionFeedback qf = feedbackByQuestion.get(qNum);
            QuestionFeedbackDto feedbackDto = qf == null
                    ? null
                    : new QuestionFeedbackDto(
                            qf.getParagraph(),
                            qf.getSource(),
                            qf.isStale(),
                            qf.getVlmCall() != null ? qf.getVlmCall().getId() : null,
                            qf.getUpdatedAt());

            questionDtos.add(new SheetQuestionReviewDto(
                    qNum,
                    q.getStatement(),
                    q.getCorrectOption(),
                    ra != null ? ra.getMark() : null,
                    ra != null ? ra.getConfidence() : null,
                    currentMark,
                    source,
                    isCorrect,
                    deterministicBlock,
                    feedbackDto,
                    List.copyOf(flagsByQuestion.getOrDefault(qNum, List.of()))));
        }

        List<String> blockers = computeReviewBlockers(sheet, allFlags, feedbackByQuestion);
        boolean canMarkReviewed = EDITABLE_REVIEW_STATUSES.contains(sheet.getStatus()) && blockers.isEmpty();

        SheetReadingDto readingDto = latestReading == null
                ? null
                : new SheetReadingDto(
                        latestReading.getId(),
                        latestReading.getVlmCall().getId(),
                        latestReading.isJsonValid(),
                        latestReading.getRaRead(),
                        latestReading.isRaFormatValid(),
                        latestReading.getRaConfidence(),
                        latestReading.getCreatedAt());

        // Vizinhos na fila ordenada por prioridade da avaliação
        List<AnswerSheetSummaryDto> orderedQueue = sheetUploadService.listSheets(
                teacherId,
                assessment.getId(),
                null,
                null);
        Long previousSheetId = null;
        Long nextSheetId = null;
        Long nextPendingSheetId = null;

        int currentIdx = -1;
        for (int i = 0; i < orderedQueue.size(); i++) {
            if (orderedQueue.get(i).id().equals(sheetId)) {
                currentIdx = i;
                break;
            }
        }
        if (currentIdx > 0) {
            previousSheetId = orderedQueue.get(currentIdx - 1).id();
        }
        if (currentIdx >= 0 && currentIdx + 1 < orderedQueue.size()) {
            nextSheetId = orderedQueue.get(currentIdx + 1).id();
        }
        for (int offset = 1; offset <= orderedQueue.size(); offset++) {
            int idx = currentIdx >= 0 ? (currentIdx + offset) % orderedQueue.size() : offset - 1;
            AnswerSheetSummaryDto candidate = orderedQueue.get(idx);
            if (!candidate.id().equals(sheetId) && candidate.status() == AnswerSheetStatus.AWAITING_REVIEW) {
                nextPendingSheetId = candidate.id();
                break;
            }
        }

        Student student = sheet.getStudent();
        AppUser reviewer = sheet.getReviewedBy();

        return new AnswerSheetDetailDto(
                sheet.getId(),
                assessment.getId(),
                assessment.getTitle(),
                classroom.getId(),
                classroom.getName(),
                classroom.getTerm(),
                sheet.getOriginalFilename(),
                sheet.getImageMime(),
                sheet.getStatus(),
                sheet.getAttempts(),
                sheet.getLastError(),
                student != null ? student.getId() : null,
                student != null ? student.getName() : null,
                student != null ? student.getRa() : null,
                sheet.getRaFinal(),
                sheet.getScore(),
                reviewer != null ? reviewer.getName() : null,
                sheet.getReviewedAt(),
                sheet.getPublishedAt(),
                sheet.getCreatedAt(),
                readingDto,
                List.copyOf(sheetFlags),
                List.copyOf(questionDtos),
                canMarkReviewed,
                List.copyOf(blockers),
                previousSheetId,
                nextSheetId,
                nextPendingSheetId);
    }

    private List<String> computeReviewBlockers(
            AnswerSheet sheet,
            List<ReviewFlag> flags,
            Map<Integer, QuestionFeedback> feedbackByQuestion) {
        List<String> blockers = new ArrayList<>();

        if (sheet.getStudent() == null) {
            blockers.add("A folha não possui aluno associado (selecione um aluno da turma).");
        }

        for (ReviewFlag flag : flags) {
            if (flag.isResolved()) {
                continue;
            }
            switch (flag.getType()) {
                case RA_INVALID -> blockers.add("Sinal de RA inválido não resolvido (associe o aluno correto da turma).");
                case RA_NOT_FOUND -> blockers.add("Sinal de RA não encontrado na turma não resolvido.");
                case RA_DUPLICATE -> blockers.add("Há outra folha desta avaliação associada ao mesmo aluno (RA duplicado).");
                case FEEDBACK_PENDING -> {
                    if (flag.getQuestionNumber() == null) {
                        blockers.add("A geração de feedback da folha está pendente (regenere ou edite os parágrafos).");
                    } else {
                        blockers.add("Questão " + flag.getQuestionNumber()
                                + ": sinal de feedback pendente não resolvido (confirme, edite ou regenere o parágrafo).");
                    }
                }
                default -> {
                    // Demais sinais (MULTIPLE, ILLEGIBLE, LOW_CONFIDENCE, JSON_INVALID) são resolvidos ao concluir a revisão
                }
            }
        }

        for (int q = 1; q <= layoutSpec.questionCount(); q++) {
            QuestionFeedback qf = feedbackByQuestion.get(q);
            if (qf == null || qf.getParagraph() == null || qf.getParagraph().isBlank()) {
                blockers.add("Questão " + q + ": parágrafo de feedback ausente.");
            } else if (qf.isStale()) {
                blockers.add("Questão " + q + ": parágrafo de feedback desatualizado após alteração da marcação.");
            }
        }

        return blockers;
    }

    private static void ensureEditableForReview(AnswerSheet sheet) {
        if (sheet.getStatus() == AnswerSheetStatus.PUBLISHED) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "SHEET_ALREADY_PUBLISHED",
                    "Folha já publicada",
                    "Despublique a folha antes de alterar a revisão.");
        }
        if (!EDITABLE_REVIEW_STATUSES.contains(sheet.getStatus())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "SHEET_NOT_READY_FOR_REVIEW",
                    "Folha ainda não está disponível para revisão",
                    "A folha precisa concluir o processamento inicial antes de ser revisada.");
        }
    }

    private AppUser loadTeacherOrThrow(Long teacherId) {
        return userRepository.findById(teacherId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED,
                        "USER_NOT_FOUND",
                        "Usuário não encontrado",
                        "Sua sessão expirou. Faça login novamente."));
    }

    private static String skipReasonForStatus(AnswerSheetStatus status) {
        return switch (status) {
            case AWAITING_REVIEW -> "Aguardando revisão do professor.";
            case QUEUED, PROCESSING, UNAVAILABLE -> "Ainda em processamento na fila.";
            case FAILED -> "Processamento falhou e aguarda reprocessamento.";
            case REVIEWED, PUBLISHED -> "";
        };
    }

    private static ApiException sheetNotFound() {
        return new ApiException(
                HttpStatus.NOT_FOUND,
                "SHEET_NOT_FOUND",
                "Folha não encontrada",
                "A folha de respostas solicitada não existe ou não pertence a você.");
    }

    private static ApiException assessmentNotFound() {
        return new ApiException(
                HttpStatus.NOT_FOUND,
                "ASSESSMENT_NOT_FOUND",
                "Avaliação não encontrada",
                "A avaliação solicitada não existe ou não pertence a você.");
    }
}
