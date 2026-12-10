package br.edu.utfpr.edufeed.classroom.service;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;

import br.edu.utfpr.edufeed.classroom.domain.Student;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DefaultClassroomPortsConfig {

    @Bean
    @ConditionalOnMissingBean(ClassroomAssessmentPort.class)
    public ClassroomAssessmentPort defaultClassroomAssessmentPort() {
        return new ClassroomAssessmentPort() {
            @Override
            public long countByClassroomId(Long classroomId) {
                return 0L;
            }

            @Override
            public Map<Long, Long> countByClassroomIds(Collection<Long> classroomIds) {
                return Collections.emptyMap();
            }
        };
    }

    @Bean
    @ConditionalOnMissingBean(StudentSheetAssociationPort.class)
    public StudentSheetAssociationPort defaultStudentSheetAssociationPort() {
        return new StudentSheetAssociationPort() {
            @Override
            public long countAssociatedSheets(Long studentId) {
                return 0L;
            }

            @Override
            public Map<Long, Long> countAssociatedSheetsByStudentIds(Collection<Long> studentIds) {
                return Collections.emptyMap();
            }

            @Override
            public void reassignUnpublishedSheetsOnRaChange(Student student, String oldRa, String newRa) {
                // Sem folhas até a Spec 13/14
            }
        };
    }
}
