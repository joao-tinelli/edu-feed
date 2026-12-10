package br.edu.utfpr.edufeed.classroom.service;

import java.util.Collection;
import java.util.Map;

/**
 * Porta consultada por {@link ClassroomService} para contagem de avaliações por turma
 * e bloqueio de exclusão de turmas com avaliações (implementada pelo módulo {@code assessment} na Spec 12).
 */
public interface ClassroomAssessmentPort {

    long countByClassroomId(Long classroomId);

    Map<Long, Long> countByClassroomIds(Collection<Long> classroomIds);
}
