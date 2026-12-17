package br.edu.utfpr.edufeed.assessment.repository;

import java.util.List;

import br.edu.utfpr.edufeed.assessment.domain.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    List<Question> findAllByAssessmentIdOrderByNumberAsc(Long assessmentId);

    @Query("select distinct q from Question q left join fetch q.options where q.assessment.id = :assessmentId order by q.number asc")
    List<Question> findAllByAssessmentIdWithOptions(@Param("assessmentId") Long assessmentId);
}
