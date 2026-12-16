package br.edu.utfpr.edufeed.assessment.service;

import java.time.Clock;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.edu.utfpr.edufeed.assessment.domain.Assessment;
import br.edu.utfpr.edufeed.assessment.domain.AssessmentStatus;
import br.edu.utfpr.edufeed.assessment.domain.JustificationStatus;
import br.edu.utfpr.edufeed.assessment.domain.Option;
import br.edu.utfpr.edufeed.assessment.domain.Question;
import br.edu.utfpr.edufeed.assessment.repository.AssessmentRepository;
import br.edu.utfpr.edufeed.assessment.repository.QuestionRepository;
import br.edu.utfpr.edufeed.assessment.web.AssessmentDetailDto;
import br.edu.utfpr.edufeed.assessment.web.AssessmentSummaryDto;
import br.edu.utfpr.edufeed.assessment.web.CreateAssessmentRequest;
import br.edu.utfpr.edufeed.assessment.web.OptionDto;
import br.edu.utfpr.edufeed.assessment.web.QuestionDto;
import br.edu.utfpr.edufeed.assessment.web.UpdateAssessmentRequest;
import br.edu.utfpr.edufeed.assessment.web.UpdateOptionInput;
import br.edu.utfpr.edufeed.assessment.web.UpdateQuestionInput;
import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import br.edu.utfpr.edufeed.classroom.repository.ClassroomRepository;
import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import br.edu.utfpr.edufeed.common.web.ApiException;
import br.edu.utfpr.edufeed.vlm.domain.VlmCall;
import br.edu.utfpr.edufeed.vlm.domain.VlmOutcome;
import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;
import br.edu.utfpr.edufeed.vlm.service.PromptTemplateService;
import br.edu.utfpr.edufeed.vlm.service.VlmCallRecorder;
import br.edu.utfpr.edufeed.vlm.service.VlmCostCalculator;
import br.edu.utfpr.edufeed.vlm.service.VlmJsonValidator;
import br.edu.utfpr.edufeed.vlm.service.VlmProvider;
import br.edu.utfpr.edufeed.vlm.service.VlmProviderException;
import br.edu.utfpr.edufeed.vlm.service.VlmRequest;
import br.edu.utfpr.edufeed.vlm.service.VlmResponse;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssessmentService {

    private static final Logger log = LoggerFactory.getLogger(AssessmentService.class);
    private static final String JUSTIFICATION_PROMPT_RESOURCE = "justificativas_v1.txt";
    private static final String JUSTIFICATION_PROMPT_VERSION = "justificativas_v1";
    private static final String JUSTIFICATION_SCHEMA_RESOURCE = "esquema_justificativas.json";

    private final AssessmentRepository assessmentRepository;
    private final QuestionRepository questionRepository;
    private final ClassroomRepository classroomRepository;
    private final LayoutSpec layoutSpec;
    private final AssessmentCompletenessValidator completenessValidator;
    private final AssessmentSheetPort sheetPort;
    private final PromptTemplateService promptTemplateService;
    private final VlmJsonValidator vlmJsonValidator;
    private final VlmProvider vlmProvider;
    private final VlmCallRecorder vlmCallRecorder;
    private final VlmCostCalculator vlmCostCalculator;
    private final Clock clock;
    private final String draftModel;

    public AssessmentService(
            AssessmentRepository assessmentRepository,
            QuestionRepository questionRepository,
            ClassroomRepository classroomRepository,
            LayoutSpec layoutSpec,
            AssessmentCompletenessValidator completenessValidator,
            AssessmentSheetPort sheetPort,
            PromptTemplateService promptTemplateService,
            VlmJsonValidator vlmJsonValidator,
            VlmProvider vlmProvider,
            VlmCallRecorder vlmCallRecorder,
            VlmCostCalculator vlmCostCalculator,
            Clock clock,
            @Value("${edufeed.vlm.draft-model:gemma-4-31b-it}") String draftModel) {
        this.assessmentRepository = assessmentRepository;
        this.questionRepository = questionRepository;
        this.classroomRepository = classroomRepository;
        this.layoutSpec = layoutSpec;
        this.completenessValidator = completenessValidator;
        this.sheetPort = sheetPort;
        this.promptTemplateService = promptTemplateService;
        this.vlmJsonValidator = vlmJsonValidator;
        this.vlmProvider = vlmProvider;
        this.vlmCallRecorder = vlmCallRecorder;
        this.vlmCostCalculator = vlmCostCalculator;
        this.clock = clock;
        this.draftModel = draftModel;
    }

    @Transactional(readOnly = true)
    public List<AssessmentSummaryDto> listByClassroom(Long teacherId, Long classroomId) {
        loadOwnedClassroom(teacherId, classroomId);
        List<Assessment> assessments = assessmentRepository.findAllByClassroomIdOrderByCreatedAtDescIdDesc(classroomId);
        if (assessments.isEmpty()) {
            return List.of();
        }
        List<Long> ids = assessments.stream().map(Assessment::getId).toList();
        Map<Long, Long> sheetCounts = sheetPort.countByAssessmentIds(ids);

        return assessments.stream()
                .map(a -> new AssessmentSummaryDto(
                        a.getId(),
                        classroomId,
                        a.getTitle(),
                        a.getAppliedOn(),
                        a.getLayoutVersion(),
                        a.getStatus(),
                        sheetCounts.getOrDefault(a.getId(), 0L),
                        a.getCreatedAt()))
                .toList();
    }

    @Transactional
    public AssessmentDetailDto createAssessment(Long teacherId, Long classroomId, CreateAssessmentRequest request) {
        Classroom classroom = loadOwnedClassroom(teacherId, classroomId);
        Assessment assessment = new Assessment(
                classroom,
                request.title(),
                request.appliedOn(),
                layoutSpec.layoutVersion(),
                clock.instant());

        for (int n = 1; n <= layoutSpec.questionCount(); n++) {
            Question question = new Question(assessment, n);
            for (String letter : layoutSpec.options()) {
                question.addOption(new Option(question, letter));
            }
            assessment.addQuestion(question);
        }

        Assessment saved = assessmentRepository.saveAndFlush(assessment);
        return toDetailDto(saved, saved.getQuestions(), 0L);
    }

    @Transactional(readOnly = true)
    public AssessmentDetailDto getAssessment(Long teacherId, Long assessmentId) {
        Assessment assessment = loadOwnedAssessment(teacherId, assessmentId);
        List<Question> questions = questionRepository.findAllByAssessmentIdWithOptions(assessmentId);
        long sheetCount = sheetPort.countByAssessmentId(assessmentId);
        return toDetailDto(assessment, questions, sheetCount);
    }

    @Transactional
    public AssessmentDetailDto updateAssessment(Long teacherId, Long assessmentId, UpdateAssessmentRequest request) {
        Assessment assessment = loadOwnedAssessmentForUpdate(teacherId, assessmentId);
        long sheetCount = sheetPort.countByAssessmentId(assessmentId);
        if (assessment.getStatus() == AssessmentStatus.READY && sheetCount > 0) {
            throw assessmentLockedBySheets();
        }

        validateLayoutConstraints(request.questions());

        assessment.setTitle(request.title());
        assessment.setAppliedOn(request.appliedOn());

        List<Question> questions = questionRepository.findAllByAssessmentIdWithOptions(assessmentId);
        Map<Integer, Question> questionByNumber = questions.stream()
                .collect(Collectors.toMap(Question::getNumber, Function.identity()));

        for (UpdateQuestionInput qInput : request.questions()) {
            Question question = questionByNumber.get(qInput.number());
            String normalizedCorrect = normalizeOptionalLetter(qInput.correctOption());
            boolean correctChanged = !Objects.equals(question.getCorrectOption(), normalizedCorrect);

            question.setStatement(qInput.statement());
            question.setCorrectOption(normalizedCorrect);

            Map<String, Option> optionByLetter = question.getOptions().stream()
                    .collect(Collectors.toMap(Option::getLetter, Function.identity()));

            for (UpdateOptionInput optInput : qInput.options()) {
                String letter = optInput.letter().trim().toUpperCase(Locale.ROOT);
                Option option = optionByLetter.get(letter);
                option.applyManualEdit(optInput.text(), optInput.justification(), correctChanged);
            }
        }

        List<String> missingItems = completenessValidator.findMissingItems(questions);
        if (assessment.getStatus() == AssessmentStatus.READY && !missingItems.isEmpty()) {
            assessment.setStatus(AssessmentStatus.DRAFT);
        }

        assessmentRepository.flush();
        return toDetailDto(assessment, questions, sheetCount);
    }

    @Transactional
    public AssessmentDetailDto draftJustifications(Long teacherId, Long assessmentId, int questionNumber) {
        Assessment assessment = loadOwnedAssessmentForUpdate(teacherId, assessmentId);
        validateQuestionNumber(questionNumber);

        if (assessment.getStatus() == AssessmentStatus.READY) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "ASSESSMENT_ALREADY_READY",
                    "Avaliação marcada como pronta",
                    "Volte a avaliação para rascunho antes de gerar novas justificativas pelo modelo.");
        }

        List<Question> questions = questionRepository.findAllByAssessmentIdWithOptions(assessmentId);
        Question question = findQuestionOrThrow(questions, questionNumber);
        validateQuestionReadyForDraft(question);

        Map<String, Option> optionsByLetter = question.getOptions().stream()
                .collect(Collectors.toMap(Option::getLetter, Function.identity()));

        Map<String, String> promptVars = new LinkedHashMap<>();
        promptVars.put("enunciado", question.getStatement());
        promptVars.put("correta", question.getCorrectOption());
        promptVars.put("alt_a", optionsByLetter.get("A").getText());
        promptVars.put("alt_b", optionsByLetter.get("B").getText());
        promptVars.put("alt_c", optionsByLetter.get("C").getText());
        promptVars.put("alt_d", optionsByLetter.get("D").getText());
        promptVars.put("alt_e", optionsByLetter.get("E").getText());

        String renderedPrompt = promptTemplateService.renderResource(JUSTIFICATION_PROMPT_RESOURCE, promptVars);
        String promptHash = PromptTemplateService.sha256Hex16(renderedPrompt);

        VlmCall call = new VlmCall(
                VlmPurpose.JUSTIFICATION_DRAFT,
                null,
                vlmProvider.providerName(),
                draftModel,
                Map.of("maxOutputTokens", 4096, "thinkingLevel", "minimal"),
                JUSTIFICATION_PROMPT_VERSION,
                promptHash,
                1,
                clock.instant());

        long startedNanos = System.nanoTime();
        VlmResponse response;
        try {
            response = vlmProvider.generate(
                    VlmRequest.textOnly(draftModel, renderedPrompt, VlmPurpose.JUSTIFICATION_DRAFT));
        } catch (VlmProviderException ex) {
            long latencyMs = (System.nanoTime() - startedNanos) / 1_000_000L;
            call.completeFailure(ex.getHttpStatus(), ex.getOutcome(), ex.getMessage(), latencyMs);
            VlmCall savedFailure = vlmCallRecorder.saveNewTransaction(call);
            log.info(
                    "Falha na geração de rascunho de justificativas (assessmentId={}, question={}, vlmCallId={}, outcome={})",
                    assessmentId,
                    questionNumber,
                    savedFailure.getId(),
                    ex.getOutcome());
            throw mapVlmProviderFailure(ex);
        }

        long latencyMs = (System.nanoTime() - startedNanos) / 1_000_000L;
        Optional<JsonNode> validated = vlmJsonValidator.extractAndValidate(
                response.text(),
                JUSTIFICATION_SCHEMA_RESOURCE);
        boolean jsonValid = validated.isPresent();

        call.completeSuccess(
                response.httpStatus(),
                response.modelVersion(),
                response.responseId(),
                response.text(),
                jsonValid,
                latencyMs,
                response.tokensIn(),
                response.tokensOut(),
                response.tokensThinking(),
                vlmCostCalculator.calculateEquivalentUsd(
                        draftModel,
                        response.tokensIn(),
                        response.tokensOut(),
                        response.tokensThinking()));
        VlmCall savedCall = vlmCallRecorder.saveNewTransaction(call);

        log.info(
                "Chamada VLM de rascunho registrada (assessmentId={}, question={}, vlmCallId={}, jsonValid={})",
                assessmentId,
                questionNumber,
                savedCall.getId(),
                jsonValid);

        if (!jsonValid) {
            throw new ApiException(
                    HttpStatus.BAD_GATEWAY,
                    "VLM_INVALID_JSON",
                    "Resposta inválida do modelo",
                    "O modelo retornou um formato inválido ao gerar o rascunho das justificativas. Suas justificativas já escritas foram mantidas; tente novamente.");
        }

        JsonNode justNode = validated.get().get("justificativas");
        for (String letter : layoutSpec.options()) {
            Option opt = optionsByLetter.get(letter);
            opt.applyLlmDraft(justNode.get(letter).asText(), savedCall.getId());
        }

        questionRepository.flush();
        long sheetCount = sheetPort.countByAssessmentId(assessmentId);
        return toDetailDto(assessment, questions, sheetCount);
    }

    @Transactional
    public AssessmentDetailDto approveJustifications(Long teacherId, Long assessmentId, int questionNumber) {
        Assessment assessment = loadOwnedAssessmentForUpdate(teacherId, assessmentId);
        validateQuestionNumber(questionNumber);

        List<Question> questions = questionRepository.findAllByAssessmentIdWithOptions(assessmentId);
        Question question = findQuestionOrThrow(questions, questionNumber);

        if (question.getCorrectOption() == null
                || !layoutSpec.options().contains(question.getCorrectOption())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "JUSTIFICATIONS_INCOMPLETE",
                    "Alternativa correta pendente",
                    "Selecione a alternativa correta da questão " + questionNumber + " antes de aprovar as justificativas.");
        }

        List<String> emptyLetters = question.getOptions().stream()
                .filter(o -> o.getJustification() == null || o.getJustification().isBlank())
                .map(Option::getLetter)
                .toList();
        if (!emptyLetters.isEmpty()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "JUSTIFICATIONS_INCOMPLETE",
                    "Justificativas incompletas",
                    "Preencha as justificativas das alternativas "
                            + String.join(", ", emptyLetters)
                            + " na questão " + questionNumber + " antes de aprová-las.");
        }

        question.getOptions().forEach(Option::approveJustification);
        questionRepository.flush();

        long sheetCount = sheetPort.countByAssessmentId(assessmentId);
        return toDetailDto(assessment, questions, sheetCount);
    }

    @Transactional
    public AssessmentDetailDto markReady(Long teacherId, Long assessmentId) {
        Assessment assessment = loadOwnedAssessmentForUpdate(teacherId, assessmentId);
        List<Question> questions = questionRepository.findAllByAssessmentIdWithOptions(assessmentId);
        List<String> missingItems = completenessValidator.findMissingItems(questions);

        if (!missingItems.isEmpty()) {
            String summary = missingItems.size() <= 3
                    ? String.join(" ", missingItems)
                    : String.join(" ", missingItems.subList(0, 3))
                            + " (e mais " + (missingItems.size() - 3) + " pendência(s)).";
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "ASSESSMENT_NOT_READY",
                    "Avaliação incompleta",
                    "A avaliação ainda não pode ser marcada como pronta. " + summary,
                    Map.of("missingItems", missingItems));
        }

        assessment.setStatus(AssessmentStatus.READY);
        assessmentRepository.flush();

        long sheetCount = sheetPort.countByAssessmentId(assessmentId);
        return toDetailDto(assessment, questions, sheetCount);
    }

    @Transactional
    public AssessmentDetailDto reopenDraft(Long teacherId, Long assessmentId) {
        Assessment assessment = loadOwnedAssessmentForUpdate(teacherId, assessmentId);
        long sheetCount = sheetPort.countByAssessmentId(assessmentId);
        if (sheetCount > 0) {
            throw assessmentLockedBySheets();
        }
        assessment.setStatus(AssessmentStatus.DRAFT);
        assessmentRepository.flush();

        List<Question> questions = questionRepository.findAllByAssessmentIdWithOptions(assessmentId);
        return toDetailDto(assessment, questions, sheetCount);
    }

    private void validateLayoutConstraints(List<UpdateQuestionInput> questions) {
        int expectedQuestions = layoutSpec.questionCount();
        Set<Integer> seenNumbers = new HashSet<>();

        for (UpdateQuestionInput q : questions) {
            if (q.number() < 1 || q.number() > expectedQuestions) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_QUESTION_LAYOUT",
                        "Questão fora do layout",
                        "O layout " + layoutSpec.layoutVersion() + " permite apenas questões de 1 a "
                                + expectedQuestions + " (recebida questão " + q.number() + ").");
            }
            if (!seenNumbers.add(q.number())) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_QUESTION_LAYOUT",
                        "Questão duplicada",
                        "A questão " + q.number() + " foi enviada mais de uma vez.");
            }

            String normalizedCorrect = normalizeOptionalLetter(q.correctOption());
            if (normalizedCorrect != null && !layoutSpec.options().contains(normalizedCorrect)) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_OPTION_LAYOUT",
                        "Alternativa fora do layout",
                        "Questão " + q.number() + ": alternativa correta '" + normalizedCorrect
                                + "' não é permitida no layout " + layoutSpec.layoutVersion()
                                + " (permitidas: " + String.join(", ", layoutSpec.options()) + ").");
            }

            if (q.options() == null) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_OPTION_LAYOUT",
                        "Alternativas ausentes",
                        "Questão " + q.number() + ": informe exatamente as alternativas "
                                + String.join(", ", layoutSpec.options()) + ".");
            }

            Set<String> seenLetters = new HashSet<>();
            for (UpdateOptionInput opt : q.options()) {
                String letter = opt.letter() == null ? "" : opt.letter().trim().toUpperCase(Locale.ROOT);
                if (!layoutSpec.options().contains(letter)) {
                    throw new ApiException(
                            HttpStatus.BAD_REQUEST,
                            "INVALID_OPTION_LAYOUT",
                            "Alternativa fora do layout",
                            "Questão " + q.number() + ": a alternativa '" + letter
                                    + "' não é permitida no layout " + layoutSpec.layoutVersion()
                                    + " (permitidas: " + String.join(", ", layoutSpec.options()) + ").");
                }
                if (!seenLetters.add(letter)) {
                    throw new ApiException(
                            HttpStatus.BAD_REQUEST,
                            "INVALID_OPTION_LAYOUT",
                            "Alternativa duplicada",
                            "Questão " + q.number() + ": a alternativa " + letter + " foi enviada mais de uma vez.");
                }
            }

            if (seenLetters.size() != layoutSpec.options().size()) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_OPTION_LAYOUT",
                        "Alternativas incompletas",
                        "Questão " + q.number() + ": o layout " + layoutSpec.layoutVersion()
                                + " exige exatamente as alternativas " + String.join(", ", layoutSpec.options()) + ".");
            }
        }

        if (seenNumbers.size() != expectedQuestions) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_QUESTION_LAYOUT",
                    "Número inválido de questões",
                    "O layout " + layoutSpec.layoutVersion() + " exige exatamente " + expectedQuestions
                            + " questões numeradas de 1 a " + expectedQuestions + ".");
        }
    }

    private void validateQuestionNumber(int questionNumber) {
        if (questionNumber < 1 || questionNumber > layoutSpec.questionCount()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_QUESTION_LAYOUT",
                    "Questão fora do layout",
                    "O número da questão deve estar entre 1 e " + layoutSpec.questionCount() + ".");
        }
    }

    private void validateQuestionReadyForDraft(Question question) {
        if (question.getStatement() == null || question.getStatement().isBlank()
                || question.getCorrectOption() == null
                || !layoutSpec.options().contains(question.getCorrectOption())) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "QUESTION_INCOMPLETE_FOR_DRAFT",
                    "Questão incompleta para rascunho",
                    "Preencha o enunciado, o texto das 5 alternativas e selecione a alternativa correta antes de gerar o rascunho das justificativas.");
        }
        boolean anyBlankOption = question.getOptions().stream()
                .anyMatch(o -> o.getText() == null || o.getText().isBlank());
        if (anyBlankOption) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "QUESTION_INCOMPLETE_FOR_DRAFT",
                    "Questão incompleta para rascunho",
                    "Preencha o enunciado, o texto das 5 alternativas e selecione a alternativa correta antes de gerar o rascunho das justificativas.");
        }
    }

    private static Question findQuestionOrThrow(List<Question> questions, int number) {
        return questions.stream()
                .filter(q -> q.getNumber() == number)
                .findFirst()
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "QUESTION_NOT_FOUND",
                        "Questão não encontrada",
                        "A questão solicitada não foi encontrada."));
    }

    private static String normalizeOptionalLetter(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    private static ApiException assessmentLockedBySheets() {
        return new ApiException(
                HttpStatus.CONFLICT,
                "ASSESSMENT_HAS_SHEETS",
                "Avaliação já possui folhas enviadas",
                "Esta avaliação já possui folhas de respostas enviadas e não pode voltar para rascunho nem ter suas questões alteradas.");
    }

    private static ApiException mapVlmProviderFailure(VlmProviderException ex) {
        if (ex.getOutcome() == VlmOutcome.CONFIG_ERROR) {
            return new ApiException(
                    HttpStatus.BAD_GATEWAY,
                    "VLM_CONFIG_ERROR",
                    "Erro de configuração do modelo",
                    "Não foi possível consultar o modelo de linguagem devido a um erro de configuração. Contate o administrador.");
        }
        return new ApiException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "VLM_UNAVAILABLE",
                "Modelo temporariamente indisponível",
                "O modelo de linguagem está temporariamente indisponível ou com limite de uso atingido. Suas justificativas atuais foram preservadas; tente novamente em instantes.");
    }

    private Classroom loadOwnedClassroom(Long teacherId, Long classroomId) {
        return classroomRepository.findByIdAndTeacherId(classroomId, teacherId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "CLASSROOM_NOT_FOUND",
                        "Turma não encontrada",
                        "A turma solicitada não existe ou não pertence a você."));
    }

    private Assessment loadOwnedAssessment(Long teacherId, Long assessmentId) {
        return assessmentRepository.findByIdAndTeacherId(assessmentId, teacherId)
                .orElseThrow(AssessmentService::assessmentNotFound);
    }

    private Assessment loadOwnedAssessmentForUpdate(Long teacherId, Long assessmentId) {
        return assessmentRepository.findByIdAndTeacherIdForUpdate(assessmentId, teacherId)
                .orElseThrow(AssessmentService::assessmentNotFound);
    }

    private static ApiException assessmentNotFound() {
        return new ApiException(
                HttpStatus.NOT_FOUND,
                "ASSESSMENT_NOT_FOUND",
                "Avaliação não encontrada",
                "A avaliação solicitada não existe ou não pertence a você.");
    }

    private AssessmentDetailDto toDetailDto(Assessment assessment, List<Question> questions, long sheetCount) {
        List<Question> orderedQuestions = questions.stream()
                .sorted(Comparator.comparingInt(Question::getNumber))
                .toList();

        List<String> missingItems = completenessValidator.findMissingItems(orderedQuestions);

        List<QuestionDto> questionDtos = orderedQuestions.stream()
                .map(q -> {
                    List<OptionDto> optionDtos = q.getOptions().stream()
                            .sorted(Comparator.comparing(Option::getLetter))
                            .map(o -> new OptionDto(
                                    o.getId(),
                                    o.getLetter(),
                                    o.getText(),
                                    o.getJustification(),
                                    o.getJustificationStatus(),
                                    o.getDraftVlmCallId()))
                            .toList();
                    boolean allApproved = optionDtos.size() == layoutSpec.options().size()
                            && optionDtos.stream().allMatch(o ->
                                    o.justification() != null
                                            && !o.justification().isBlank()
                                            && o.justificationStatus() == JustificationStatus.APPROVED);
                    return new QuestionDto(
                            q.getId(),
                            q.getNumber(),
                            q.getStatement(),
                            q.getCorrectOption(),
                            allApproved,
                            optionDtos);
                })
                .toList();

        Classroom classroom = assessment.getClassroom();
        return new AssessmentDetailDto(
                assessment.getId(),
                classroom.getId(),
                classroom.getName(),
                classroom.getTerm(),
                assessment.getTitle(),
                assessment.getAppliedOn(),
                assessment.getLayoutVersion(),
                assessment.getStatus(),
                sheetCount,
                missingItems.isEmpty(),
                missingItems,
                questionDtos,
                assessment.getCreatedAt());
    }
}
