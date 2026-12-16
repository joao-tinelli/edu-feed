package br.edu.utfpr.edufeed.assessment.service;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DefaultAssessmentPortsConfig {

    @Bean
    @ConditionalOnMissingBean(AssessmentSheetPort.class)
    public AssessmentSheetPort defaultAssessmentSheetPort() {
        return new AssessmentSheetPort() {
            @Override
            public long countByAssessmentId(Long assessmentId) {
                return 0L;
            }

            @Override
            public Map<Long, Long> countByAssessmentIds(Collection<Long> assessmentIds) {
                return Collections.emptyMap();
            }
        };
    }
}
