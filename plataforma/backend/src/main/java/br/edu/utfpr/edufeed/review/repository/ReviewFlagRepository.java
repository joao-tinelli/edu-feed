package br.edu.utfpr.edufeed.review.repository;

import java.util.Collection;
import java.util.List;

import br.edu.utfpr.edufeed.review.domain.ReviewFlag;
import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewFlagRepository extends JpaRepository<ReviewFlag, Long> {

    interface SheetFlagCount {
        Long getAnswerSheetId();
        long getTotal();
    }

    List<ReviewFlag> findAllByAnswerSheetIdOrderByIdAsc(Long answerSheetId);

    @Query("""
            select f from ReviewFlag f
            where f.answerSheet.id in :sheetIds and f.resolved = false
            order by f.id asc
            """)
    List<ReviewFlag> findUnresolvedByAnswerSheetIds(@Param("sheetIds") Collection<Long> sheetIds);

    void deleteAllByAnswerSheetId(Long answerSheetId);

    long countByAnswerSheetIdAndResolvedFalse(Long answerSheetId);

    @Query("""
            select f.answerSheet.id as answerSheetId, count(f.id) as total
            from ReviewFlag f
            where f.answerSheet.id in :sheetIds and f.resolved = false
            group by f.answerSheet.id
            """)
    List<SheetFlagCount> countUnresolvedByAnswerSheetIds(@Param("sheetIds") Collection<Long> sheetIds);

    @Query("""
            select f from ReviewFlag f
            join fetch f.answerSheet s
            where s.assessment.id = :assessmentId
              and f.type = :type
              and f.questionNumber is null
            """)
    List<ReviewFlag> findSheetLevelFlagsByAssessmentIdAndType(
            @Param("assessmentId") Long assessmentId,
            @Param("type") ReviewFlagType type);
}
