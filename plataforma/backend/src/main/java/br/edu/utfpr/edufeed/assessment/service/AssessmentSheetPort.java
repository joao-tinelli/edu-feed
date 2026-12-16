package br.edu.utfpr.edufeed.assessment.service;

import java.util.Collection;
import java.util.Map;

/**
 * Porta consultada por {@link AssessmentService} para contagem de folhas enviadas por avaliação
 * e bloqueio de retorno {@code READY -> DRAFT} quando já houver folhas (implementada na Spec 13).
 */
public interface AssessmentSheetPort {

    long countByAssessmentId(Long assessmentId);

    Map<Long, Long> countByAssessmentIds(Collection<Long> assessmentIds);
}
