package br.edu.utfpr.edufeed.sheet.service;

import br.edu.utfpr.edufeed.reading.domain.Reading;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;

/**
 * Ponto de extensão acionado na mesma transação logo após persistir {@link Reading} e associar o aluno pelo RA,
 * antes de concluir a folha em {@code AWAITING_REVIEW} (implementado nas Specs 14 e 15 para nota, sinais e feedback).
 */
@FunctionalInterface
public interface SheetPostReadingHook {

    void afterReading(AnswerSheet sheet, Reading reading);
}
