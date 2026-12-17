package br.edu.utfpr.edufeed.sheet.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.edu.utfpr.edufeed.assessment.service.AssessmentSheetPort;
import br.edu.utfpr.edufeed.classroom.domain.Student;
import br.edu.utfpr.edufeed.classroom.service.StudentSheetAssociationPort;
import br.edu.utfpr.edufeed.reading.domain.Reading;
import br.edu.utfpr.edufeed.reading.repository.ReadingRepository;
import br.edu.utfpr.edufeed.reading.service.SheetReadingConsolidationService;
import br.edu.utfpr.edufeed.review.domain.ReviewFlag;
import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;
import br.edu.utfpr.edufeed.review.repository.ReviewFlagRepository;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.sheet.repository.AnswerSheetRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SheetPortsAdapter implements AssessmentSheetPort, StudentSheetAssociationPort {

    private final AnswerSheetRepository sheetRepository;
    private final ReadingRepository readingRepository;
    private final ReviewFlagRepository reviewFlagRepository;
    private final SheetReadingConsolidationService consolidationService;
    private final Clock clock;

    public SheetPortsAdapter(
            AnswerSheetRepository sheetRepository,
            ReadingRepository readingRepository,
            ReviewFlagRepository reviewFlagRepository,
            SheetReadingConsolidationService consolidationService,
            Clock clock) {
        this.sheetRepository = sheetRepository;
        this.readingRepository = readingRepository;
        this.reviewFlagRepository = reviewFlagRepository;
        this.consolidationService = consolidationService;
        this.clock = clock;
    }

    @Override
    public long countByAssessmentId(Long assessmentId) {
        return sheetRepository.countByAssessmentId(assessmentId);
    }

    @Override
    public Map<Long, Long> countByAssessmentIds(Collection<Long> assessmentIds) {
        if (assessmentIds == null || assessmentIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return sheetRepository.countByAssessmentIds(assessmentIds).stream()
                .collect(Collectors.toMap(
                        AnswerSheetRepository.AssessmentSheetCount::getAssessmentId,
                        AnswerSheetRepository.AssessmentSheetCount::getTotal));
    }

    @Override
    public long countAssociatedSheets(Long studentId) {
        return sheetRepository.countByStudentId(studentId);
    }

    @Override
    public Map<Long, Long> countAssociatedSheetsByStudentIds(Collection<Long> studentIds) {
        if (studentIds == null || studentIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return sheetRepository.countByStudentIds(studentIds).stream()
                .collect(Collectors.toMap(
                        AnswerSheetRepository.StudentSheetCount::getStudentId,
                        AnswerSheetRepository.StudentSheetCount::getTotal));
    }

    @Override
    @Transactional
    public void reassignUnpublishedSheetsOnRaChange(Student student, String oldRa, String newRa) {
        List<AnswerSheet> unpublished = sheetRepository.findUnpublishedByClassroomId(
                student.getClassroom().getId());
        if (unpublished.isEmpty()) {
            return;
        }
        List<Long> sheetIds = unpublished.stream().map(AnswerSheet::getId).toList();
        Map<Long, Reading> latestBySheet = readingRepository.findLatestByAnswerSheetIds(sheetIds).stream()
                .collect(Collectors.toMap(r -> r.getAnswerSheet().getId(), Function.identity()));

        Instant now = clock.instant();
        Set<Long> affectedAssessmentIds = new HashSet<>();

        for (AnswerSheet sheet : unpublished) {
            Reading latest = latestBySheet.get(sheet.getId());
            String effectiveRa = sheet.getRaFinal();
            if (effectiveRa == null) {
                effectiveRa = (latest != null && latest.isRaFormatValid()) ? latest.getRaRead() : null;
            }
            if (Objects.equals(effectiveRa, newRa)) {
                sheet.setStudent(student);
                affectedAssessmentIds.add(sheet.getAssessment().getId());
                removeSheetLevelFlagIfPresent(sheet.getId(), ReviewFlagType.RA_NOT_FOUND);
            } else if (sheet.getStudent() != null
                    && Objects.equals(sheet.getStudent().getId(), student.getId())
                    && Objects.equals(effectiveRa, oldRa)) {
                sheet.setStudent(null);
                affectedAssessmentIds.add(sheet.getAssessment().getId());
                if (latest != null && latest.isJsonValid() && latest.isRaFormatValid()) {
                    ensureSheetLevelFlagPresent(sheet, ReviewFlagType.RA_NOT_FOUND, now);
                }
            }
        }

        sheetRepository.flush();
        reviewFlagRepository.flush();
        for (Long assessmentId : affectedAssessmentIds) {
            consolidationService.reconcileAssessmentDuplicateFlags(assessmentId, now);
        }
    }

    private void removeSheetLevelFlagIfPresent(Long sheetId, ReviewFlagType type) {
        reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheetId).stream()
                .filter(f -> f.getQuestionNumber() == null && f.getType() == type)
                .forEach(reviewFlagRepository::delete);
    }

    private void ensureSheetLevelFlagPresent(AnswerSheet sheet, ReviewFlagType type, Instant now) {
        boolean exists = reviewFlagRepository.findAllByAnswerSheetIdOrderByIdAsc(sheet.getId()).stream()
                .anyMatch(f -> f.getQuestionNumber() == null && f.getType() == type);
        if (!exists) {
            reviewFlagRepository.save(new ReviewFlag(sheet, type, null, now));
        }
    }
}
