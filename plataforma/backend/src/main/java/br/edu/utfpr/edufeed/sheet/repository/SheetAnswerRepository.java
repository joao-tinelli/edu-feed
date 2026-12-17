package br.edu.utfpr.edufeed.sheet.repository;

import java.util.List;

import br.edu.utfpr.edufeed.sheet.domain.SheetAnswer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SheetAnswerRepository extends JpaRepository<SheetAnswer, Long> {

    List<SheetAnswer> findAllByAnswerSheetIdOrderByQuestionNumberAsc(Long answerSheetId);

    void deleteAllByAnswerSheetId(Long answerSheetId);
}
