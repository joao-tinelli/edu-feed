package br.edu.utfpr.edufeed.classroom.service;

import java.util.Collection;
import java.util.Map;

import br.edu.utfpr.edufeed.classroom.domain.Student;

/**
 * Porta consultada ao editar o RA de um aluno que já possui folhas de respostas associadas
 * (implementada pelo módulo {@code sheet} na Spec 13/14).
 */
public interface StudentSheetAssociationPort {

    long countAssociatedSheets(Long studentId);

    Map<Long, Long> countAssociatedSheetsByStudentIds(Collection<Long> studentIds);

    void reassignUnpublishedSheetsOnRaChange(Student student, String oldRa, String newRa);
}
