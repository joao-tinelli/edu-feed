package br.edu.utfpr.edufeed.sheet.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.edu.utfpr.edufeed.assessment.domain.Assessment;
import br.edu.utfpr.edufeed.assessment.domain.AssessmentStatus;
import br.edu.utfpr.edufeed.assessment.repository.AssessmentRepository;
import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.repository.AppUserRepository;
import br.edu.utfpr.edufeed.classroom.domain.Student;
import br.edu.utfpr.edufeed.common.web.ApiException;
import br.edu.utfpr.edufeed.reading.domain.Reading;
import br.edu.utfpr.edufeed.reading.domain.ReadingAnswer;
import br.edu.utfpr.edufeed.reading.repository.ReadingRepository;
import br.edu.utfpr.edufeed.reading.service.SheetReadingConsolidationService;
import br.edu.utfpr.edufeed.review.domain.ReviewFlag;
import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;
import br.edu.utfpr.edufeed.review.repository.ReviewFlagRepository;
import br.edu.utfpr.edufeed.review.service.ReviewQueuePriorityComparator;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus;
import br.edu.utfpr.edufeed.sheet.domain.UploadBatch;
import br.edu.utfpr.edufeed.sheet.repository.AnswerSheetRepository;
import br.edu.utfpr.edufeed.sheet.repository.UploadBatchRepository;
import br.edu.utfpr.edufeed.sheet.web.AnswerSheetSummaryDto;
import br.edu.utfpr.edufeed.sheet.web.UploadBatchResultDto;
import br.edu.utfpr.edufeed.sheet.web.UploadRejectedFileDto;
import br.edu.utfpr.edufeed.storage.ImageSignatureValidator;
import br.edu.utfpr.edufeed.storage.ImageStorage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class SheetUploadService {

    public static final int MAX_FILES_PER_BATCH = 60;

    private record ValidatedUploadCandidate(
            String originalFilename,
            String imageKey,
            String mimeType,
            byte[] bytes
    ) {
    }

    private final AssessmentRepository assessmentRepository;
    private final AppUserRepository userRepository;
    private final UploadBatchRepository batchRepository;
    private final AnswerSheetRepository sheetRepository;
    private final ReadingRepository readingRepository;
    private final ReviewFlagRepository reviewFlagRepository;
    private final SheetReadingConsolidationService consolidationService;
    private final ImageStorage imageStorage;
    private final Clock clock;
    private final int uploadMaxMb;
    private final long uploadMaxBytes;

    public SheetUploadService(
            AssessmentRepository assessmentRepository,
            AppUserRepository userRepository,
            UploadBatchRepository batchRepository,
            AnswerSheetRepository sheetRepository,
            ReadingRepository readingRepository,
            ReviewFlagRepository reviewFlagRepository,
            SheetReadingConsolidationService consolidationService,
            ImageStorage imageStorage,
            Clock clock,
            @Value("${edufeed.storage.upload-max-mb:15}") int uploadMaxMb) {
        this.assessmentRepository = assessmentRepository;
        this.userRepository = userRepository;
        this.batchRepository = batchRepository;
        this.sheetRepository = sheetRepository;
        this.readingRepository = readingRepository;
        this.reviewFlagRepository = reviewFlagRepository;
        this.consolidationService = consolidationService;
        this.imageStorage = imageStorage;
        this.clock = clock;
        this.uploadMaxMb = Math.max(1, uploadMaxMb);
        this.uploadMaxBytes = (long) this.uploadMaxMb * 1024L * 1024L;
    }

    @Transactional
    public UploadBatchResultDto uploadBatch(Long teacherId, Long assessmentId, List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "UPLOAD_EMPTY",
                    "Nenhum arquivo enviado",
                    "Selecione pelo menos uma foto para enviar.");
        }
        if (files.size() > MAX_FILES_PER_BATCH) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "UPLOAD_TOO_MANY_FILES",
                    "Limite de arquivos excedido",
                    "O envio em lote aceita no máximo " + MAX_FILES_PER_BATCH + " fotos por vez.");
        }

        Assessment assessment = assessmentRepository.findByIdAndTeacherIdForUpdate(assessmentId, teacherId)
                .orElseThrow(SheetUploadService::assessmentNotFound);

        if (assessment.getStatus() != AssessmentStatus.READY) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "ASSESSMENT_NOT_READY_FOR_UPLOAD",
                    "Avaliação ainda não está pronta",
                    "A avaliação precisa estar marcada como pronta antes de receber fotos das folhas de respostas.");
        }

        AppUser teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED,
                        "USER_NOT_FOUND",
                        "Usuário não encontrado",
                        "Sua sessão expirou. Faça login novamente."));

        List<ValidatedUploadCandidate> candidates = new ArrayList<>();
        List<UploadRejectedFileDto> rejected = new ArrayList<>();
        Set<String> seenKeysInBatch = new HashSet<>();

        for (MultipartFile file : files) {
            String filename = safeDisplayName(file.getOriginalFilename());
            if (file.isEmpty() || file.getSize() == 0) {
                rejected.add(new UploadRejectedFileDto(filename, "O arquivo enviado está vazio."));
                continue;
            }
            if (file.getSize() > uploadMaxBytes) {
                rejected.add(new UploadRejectedFileDto(
                        filename,
                        "O arquivo excede o tamanho máximo permitido de " + uploadMaxMb + " MB."));
                continue;
            }

            byte[] bytes;
            try {
                bytes = file.getBytes();
            } catch (IOException ex) {
                rejected.add(new UploadRejectedFileDto(filename, "Não foi possível ler os bytes do arquivo enviado."));
                continue;
            }

            if (bytes.length > uploadMaxBytes) {
                rejected.add(new UploadRejectedFileDto(
                        filename,
                        "O arquivo excede o tamanho máximo permitido de " + uploadMaxMb + " MB."));
                continue;
            }

            Optional<String> detectedMime = ImageSignatureValidator.detectMimeType(bytes);
            if (detectedMime.isEmpty()) {
                rejected.add(new UploadRejectedFileDto(
                        filename,
                        "Formato de arquivo inválido. Envie apenas imagens JPEG ou PNG autênticas."));
                continue;
            }

            String imageKey = ImageSignatureValidator.sha256Hex(bytes);
            if (!seenKeysInBatch.add(imageKey)
                    || sheetRepository.existsByAssessmentIdAndImageKey(assessmentId, imageKey)) {
                rejected.add(new UploadRejectedFileDto(
                        filename,
                        "Esta imagem já foi enviada para esta avaliação (arquivo duplicado)."));
                continue;
            }

            candidates.add(new ValidatedUploadCandidate(filename, imageKey, detectedMime.get(), bytes));
        }

        if (candidates.isEmpty()) {
            return new UploadBatchResultDto(null, 0, rejected.size(), List.of(), List.copyOf(rejected));
        }

        Instant now = clock.instant();
        UploadBatch savedBatch = batchRepository.save(new UploadBatch(assessment, teacher, candidates.size(), now));

        List<AnswerSheetSummaryDto> acceptedDtos = new ArrayList<>(candidates.size());
        for (ValidatedUploadCandidate candidate : candidates) {
            imageStorage.save(candidate.imageKey(), candidate.bytes());
            AnswerSheet savedSheet = sheetRepository.save(new AnswerSheet(
                    assessment,
                    savedBatch,
                    candidate.imageKey(),
                    candidate.mimeType(),
                    candidate.originalFilename(),
                    now));
            acceptedDtos.add(toSummaryDto(savedSheet, null, List.of()));
        }
        sheetRepository.flush();

        return new UploadBatchResultDto(
                savedBatch.getId(),
                acceptedDtos.size(),
                rejected.size(),
                List.copyOf(acceptedDtos),
                List.copyOf(rejected));
    }

    @Transactional(readOnly = true)
    public List<AnswerSheetSummaryDto> listSheets(
            Long teacherId,
            Long assessmentId,
            AnswerSheetStatus statusFilter,
            ReviewFlagType flagTypeFilter) {
        assessmentRepository.findByIdAndTeacherId(assessmentId, teacherId)
                .orElseThrow(SheetUploadService::assessmentNotFound);

        List<AnswerSheet> sheets = sheetRepository.findAllByAssessmentIdWithStudentOrderByLatest(assessmentId);
        if (sheets.isEmpty()) {
            return List.of();
        }

        List<AnswerSheet> filtered = statusFilter == null
                ? sheets
                : sheets.stream().filter(s -> s.getStatus() == statusFilter).toList();
        if (filtered.isEmpty()) {
            return List.of();
        }

        List<Long> sheetIds = filtered.stream().map(AnswerSheet::getId).toList();
        Map<Long, Reading> latestReadingBySheet = readingRepository
                .findLatestWithAnswersByAnswerSheetIds(sheetIds)
                .stream()
                .collect(Collectors.toMap(r -> r.getAnswerSheet().getId(), Function.identity()));

        Map<Long, List<ReviewFlag>> unresolvedFlagsBySheet = new HashMap<>();
        for (ReviewFlag flag : reviewFlagRepository.findUnresolvedByAnswerSheetIds(sheetIds)) {
            unresolvedFlagsBySheet
                    .computeIfAbsent(flag.getAnswerSheet().getId(), k -> new ArrayList<>())
                    .add(flag);
        }

        return filtered.stream()
                .map(s -> toSummaryDto(
                        s,
                        latestReadingBySheet.get(s.getId()),
                        unresolvedFlagsBySheet.getOrDefault(s.getId(), List.of())))
                .filter(dto -> flagTypeFilter == null || dto.unresolvedFlagTypes().contains(flagTypeFilter))
                .sorted(ReviewQueuePriorityComparator.INSTANCE)
                .toList();
    }

    @Transactional
    public AnswerSheetSummaryDto reprocessSheet(Long teacherId, Long sheetId) {
        AnswerSheet sheet = sheetRepository.findByIdAndTeacherIdForUpdate(sheetId, teacherId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "SHEET_NOT_FOUND",
                        "Folha não encontrada",
                        "A folha de respostas solicitada não existe ou não pertence a você."));

        if (sheet.getStatus() == AnswerSheetStatus.PUBLISHED) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "SHEET_ALREADY_PUBLISHED",
                    "Folha já publicada",
                    "Despublique a folha antes de solicitar um novo processamento.");
        }
        if (sheet.getStatus() == AnswerSheetStatus.PROCESSING) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "SHEET_CURRENTLY_PROCESSING",
                    "Folha em processamento",
                    "Esta folha já está sendo processada neste momento.");
        }

        sheet.requeue(clock.instant());
        consolidationService.clearConsolidationAndReconcileOnRequeue(sheet);

        List<Reading> readings = readingRepository.findAllByAnswerSheetIdWithAnswersOrderByLatest(sheetId);
        Reading latest = readings.isEmpty() ? null : readings.getFirst();
        return toSummaryDto(sheet, latest, List.of());
    }

    public static AnswerSheetSummaryDto toSummaryDto(
            AnswerSheet sheet,
            Reading latestReading,
            List<ReviewFlag> unresolvedFlags) {
        Student student = sheet.getStudent();
        Set<ReviewFlagType> distinctTypes = new LinkedHashSet<>();
        if (unresolvedFlags != null) {
            for (ReviewFlag f : unresolvedFlags) {
                distinctTypes.add(f.getType());
            }
        }
        int flagCount = unresolvedFlags == null ? 0 : unresolvedFlags.size();
        BigDecimal minConfidence = computeMinConfidence(latestReading);

        return new AnswerSheetSummaryDto(
                sheet.getId(),
                sheet.getAssessment().getId(),
                sheet.getBatch().getId(),
                sheet.getOriginalFilename(),
                sheet.getImageKey(),
                sheet.getStatus(),
                sheet.getAttempts(),
                sheet.getNextAttemptAt(),
                sheet.getLastError(),
                student != null ? student.getId() : null,
                student != null ? student.getName() : null,
                student != null ? student.getRa() : null,
                latestReading != null ? latestReading.getRaRead() : null,
                latestReading != null ? latestReading.isJsonValid() : null,
                sheet.getScore(),
                flagCount,
                List.copyOf(distinctTypes),
                minConfidence,
                sheet.getReviewedAt(),
                sheet.getPublishedAt(),
                sheet.getCreatedAt());
    }

    public static BigDecimal computeMinConfidence(Reading reading) {
        if (reading == null || !reading.isJsonValid()) {
            return null;
        }
        BigDecimal min = reading.getRaConfidence();
        for (ReadingAnswer ans : reading.getAnswers()) {
            BigDecimal c = ans.getConfidence();
            if (c != null && (min == null || c.compareTo(min) < 0)) {
                min = c;
            }
        }
        return min;
    }

    private static String safeDisplayName(String original) {
        if (original == null || original.isBlank()) {
            return "arquivo-sem-nome";
        }
        return original.trim();
    }

    private static ApiException assessmentNotFound() {
        return new ApiException(
                HttpStatus.NOT_FOUND,
                "ASSESSMENT_NOT_FOUND",
                "Avaliação não encontrada",
                "A avaliação solicitada não existe ou não pertence a você.");
    }
}
