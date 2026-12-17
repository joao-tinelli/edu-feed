package br.edu.utfpr.edufeed.sheet.repository;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnswerSheetRepository extends JpaRepository<AnswerSheet, Long> {

    interface AssessmentSheetCount {
        Long getAssessmentId();
        long getTotal();
        @Query("""
            select s from AnswerSheet s
            join fetch s.assessment a
            join fetch a.classroom c
            join fetch s.student st
            where st.user.id = :userId
              and s.status = br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus.PUBLISHED
            order by s.publishedAt desc, s.id desc
            """)
    List<AnswerSheet> findPublishedByStudentUserId(@Param("userId") Long userId);
}

    interface StudentSheetCount {
        Long getStudentId();
        long getTotal();
        @Query("""
            select s from AnswerSheet s
            join fetch s.assessment a
            join fetch a.classroom c
            join fetch s.student st
            where st.user.id = :userId
              and s.status = br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus.PUBLISHED
            order by s.publishedAt desc, s.id desc
            """)
    List<AnswerSheet> findPublishedByStudentUserId(@Param("userId") Long userId);
}

    long countByAssessmentId(Long assessmentId);

    @Query("select s.assessment.id as assessmentId, count(s.id) as total from AnswerSheet s where s.assessment.id in :assessmentIds group by s.assessment.id")
    List<AssessmentSheetCount> countByAssessmentIds(@Param("assessmentIds") Collection<Long> assessmentIds);

    long countByStudentId(Long studentId);

    @Query("select s.student.id as studentId, count(s.id) as total from AnswerSheet s where s.student.id in :studentIds group by s.student.id")
    List<StudentSheetCount> countByStudentIds(@Param("studentIds") Collection<Long> studentIds);

    boolean existsByAssessmentIdAndImageKey(Long assessmentId, String imageKey);

    @Query("select s.imageKey from AnswerSheet s where s.assessment.id = :assessmentId and s.imageKey in :keys")
    Set<String> findExistingImageKeys(
            @Param("assessmentId") Long assessmentId,
            @Param("keys") Collection<String> keys);

    @Query("""
            select s from AnswerSheet s
            left join fetch s.student
            left join fetch s.reviewedBy
            where s.assessment.id = :assessmentId
            order by s.createdAt desc, s.id desc
            """)
    List<AnswerSheet> findAllByAssessmentIdWithStudentOrderByLatest(@Param("assessmentId") Long assessmentId);

    @Query("""
            select s from AnswerSheet s
            join fetch s.assessment a
            join fetch a.classroom c
            left join fetch s.student
            left join fetch s.reviewedBy
            where s.id = :sheetId and c.teacher.id = :teacherId
            """)
    Optional<AnswerSheet> findByIdAndTeacherId(
            @Param("sheetId") Long sheetId,
            @Param("teacherId") Long teacherId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select s from AnswerSheet s
            join fetch s.assessment a
            join fetch a.classroom c
            left join fetch s.student
            left join fetch s.reviewedBy
            where s.id = :sheetId and c.teacher.id = :teacherId
            """)
    Optional<AnswerSheet> findByIdAndTeacherIdForUpdate(
            @Param("sheetId") Long sheetId,
            @Param("teacherId") Long teacherId);

    @Query("""
            select s from AnswerSheet s
            join fetch s.assessment a
            join fetch a.classroom c
            left join fetch s.student
            where s.id = :sheetId
            """)
    Optional<AnswerSheet> findByIdWithAssessmentAndClassroom(@Param("sheetId") Long sheetId);

    @Query(
            value = """
                    SELECT id
                    FROM answer_sheet
                    WHERE status IN ('QUEUED', 'UNAVAILABLE')
                      AND next_attempt_at <= :now
                    ORDER BY next_attempt_at ASC, id ASC
                    FOR UPDATE SKIP LOCKED
                    LIMIT :limit
                    """,
            nativeQuery = true)
    List<Long> lockClaimableSheetIds(@Param("now") OffsetDateTime now, @Param("limit") int limit);

    @Query(
            value = """
                    SELECT id
                    FROM answer_sheet
                    WHERE status = 'AWAITING_REVIEW'
                      AND feedback_next_attempt_at IS NOT NULL
                      AND feedback_next_attempt_at <= :now
                    ORDER BY feedback_next_attempt_at ASC, id ASC
                    FOR UPDATE SKIP LOCKED
                    LIMIT :limit
                    """,
            nativeQuery = true)
    List<Long> lockClaimableFeedbackRetrySheetIds(@Param("now") OffsetDateTime now, @Param("limit") int limit);

    @Query("""
            select s from AnswerSheet s
            where s.status = br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus.PROCESSING
              and (
                  (s.processingStartedAt is not null and s.processingStartedAt <= :threshold)
                  or (s.processingStartedAt is null and s.createdAt <= :threshold)
              )
            """)
    List<AnswerSheet> findStuckProcessingSheets(@Param("threshold") Instant threshold);

    @Query("""
            select s from AnswerSheet s
            join fetch s.assessment a
            left join fetch s.student
            where a.classroom.id = :classroomId
              and s.status <> br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus.PUBLISHED
            """)
    List<AnswerSheet> findUnpublishedByClassroomId(@Param("classroomId") Long classroomId);
    @Query("""
            select s from AnswerSheet s
            join fetch s.assessment a
            join fetch a.classroom c
            join fetch s.student st
            where st.user.id = :userId
              and s.status = br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus.PUBLISHED
            order by s.publishedAt desc, s.id desc
            """)
    List<AnswerSheet> findPublishedByStudentUserId(@Param("userId") Long userId);
}
