package br.edu.utfpr.edufeed.feedback.repository;

import java.util.List;
import java.util.Optional;

import br.edu.utfpr.edufeed.feedback.domain.QuestionFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionFeedbackRepository extends JpaRepository<QuestionFeedback, Long> {

    @Query("""
            select qf from QuestionFeedback qf
            left join fetch qf.vlmCall
            where qf.answerSheet.id = :answerSheetId
            order by qf.questionNumber asc
            """)
    List<QuestionFeedback> findAllByAnswerSheetIdOrderByQuestionNumberAsc(
            @Param("answerSheetId") Long answerSheetId);

    Optional<QuestionFeedback> findByAnswerSheetIdAndQuestionNumber(
            Long answerSheetId,
            int questionNumber);

    void deleteAllByAnswerSheetId(Long answerSheetId);
}
