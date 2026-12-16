package br.edu.utfpr.edufeed.sheet.service;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.edu.utfpr.edufeed.assessment.service.AssessmentSheetPort;
import br.edu.utfpr.edufeed.classroom.domain.Student;
import br.edu.utfpr.edufeed.classroom.service.StudentSheetAssociationPort;
import br.edu.utfpr.edufeed.reading.domain.Reading;
import br.edu.utfpr.edufeed.reading.repository.ReadingRepository;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.sheet.repository.AnswerSheetRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SheetPortsAdapter implements AssessmentSheetPort, StudentSheetAssociationPort {

    private final AnswerSheetRepository sheetRepository;
    private final ReadingRepository readingRepository;

    public SheetPortsAdapter(
            AnswerSheetRepository sheetRepository,
            ReadingRepository readingRepository) {
        this.sheetRepository = sheetRepository;
        this.readingRepository = readingRepository;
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

        for (AnswerSheet sheet : unpublished) {
            String effectiveRa = sheet.getRaFinal();
            if (effectiveRa == null) {
                Reading latest = latestBySheet.get(sheet.getId());
                effectiveRa = (latest != null && latest.isRaFormatValid()) ? latest.getRaRead() : null;
            }
            if (Objects.equals(effectiveRa, newRa)) {
                sheet.setStudent(student);
            } else if (sheet.getStudent() != null
                    && Objects.equals(sheet.getStudent().getId(), student.getId())
                    && Objects.equals(effectiveRa, oldRa)) {
                sheet.setStudent(null);
            }
        }
    }
}
