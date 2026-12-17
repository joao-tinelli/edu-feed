package br.edu.utfpr.edufeed.reading.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import br.edu.utfpr.edufeed.reading.domain.Reading;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReadingRepository extends JpaRepository<Reading, Long> {

    @Query("select distinct r from Reading r left join fetch r.answers where r.answerSheet.id = :sheetId order by r.createdAt desc, r.id desc")
    List<Reading> findAllByAnswerSheetIdWithAnswersOrderByLatest(@Param("sheetId") Long sheetId);

    Optional<Reading> findTopByAnswerSheetIdOrderByCreatedAtDescIdDesc(Long answerSheetId);

    @Query("""
            select distinct r from Reading r
            left join fetch r.answers
            where r.answerSheet.id in :sheetIds
              and r.id = (
                  select max(r2.id) from Reading r2 where r2.answerSheet.id = r.answerSheet.id
              )
            """)
    List<Reading> findLatestWithAnswersByAnswerSheetIds(@Param("sheetIds") Collection<Long> sheetIds);

    @Query("""
            select r from Reading r
            where r.answerSheet.id in :sheetIds
              and r.id = (
                  select max(r2.id) from Reading r2 where r2.answerSheet.id = r.answerSheet.id
              )
            """)
    List<Reading> findLatestByAnswerSheetIds(@Param("sheetIds") Collection<Long> sheetIds);
}
