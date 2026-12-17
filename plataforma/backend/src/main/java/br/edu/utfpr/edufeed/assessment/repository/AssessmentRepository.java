package br.edu.utfpr.edufeed.assessment.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import br.edu.utfpr.edufeed.assessment.domain.Assessment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {

    interface ClassroomAssessmentCount {
        Long getClassroomId();
        long getTotal();
    }

    long countByClassroomId(Long classroomId);

    @Query("select a.classroom.id as classroomId, count(a.id) as total from Assessment a where a.classroom.id in :classroomIds group by a.classroom.id")
    List<ClassroomAssessmentCount> countByClassroomIds(@Param("classroomIds") Collection<Long> classroomIds);

    List<Assessment> findAllByClassroomIdOrderByCreatedAtDescIdDesc(Long classroomId);

    @Query("select a from Assessment a join fetch a.classroom c where a.id = :assessmentId and c.teacher.id = :teacherId")
    Optional<Assessment> findByIdAndTeacherId(
            @Param("assessmentId") Long assessmentId,
            @Param("teacherId") Long teacherId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Assessment a join fetch a.classroom c where a.id = :assessmentId and c.teacher.id = :teacherId")
    Optional<Assessment> findByIdAndTeacherIdForUpdate(
            @Param("assessmentId") Long assessmentId,
            @Param("teacherId") Long teacherId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Assessment a where a.id = :assessmentId")
    Optional<Assessment> findByIdForUpdate(@Param("assessmentId") Long assessmentId);

    boolean existsByClassroomIdAndTitleIgnoreCase(Long classroomId, String title);
}
