package br.edu.utfpr.edufeed.assessment.service;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

import br.edu.utfpr.edufeed.assessment.repository.AssessmentRepository;
import br.edu.utfpr.edufeed.classroom.service.ClassroomAssessmentPort;
import org.springframework.stereotype.Component;

@Component
public class ClassroomAssessmentAdapter implements ClassroomAssessmentPort {

    private final AssessmentRepository assessmentRepository;

    public ClassroomAssessmentAdapter(AssessmentRepository assessmentRepository) {
        this.assessmentRepository = assessmentRepository;
    }

    @Override
    public long countByClassroomId(Long classroomId) {
        return assessmentRepository.countByClassroomId(classroomId);
    }

    @Override
    public Map<Long, Long> countByClassroomIds(Collection<Long> classroomIds) {
        if (classroomIds == null || classroomIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return assessmentRepository.countByClassroomIds(classroomIds).stream()
                .collect(Collectors.toMap(
                        AssessmentRepository.ClassroomAssessmentCount::getClassroomId,
                        AssessmentRepository.ClassroomAssessmentCount::getTotal));
    }
}
