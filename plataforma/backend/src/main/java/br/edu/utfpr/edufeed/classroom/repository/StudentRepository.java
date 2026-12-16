package br.edu.utfpr.edufeed.classroom.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import br.edu.utfpr.edufeed.classroom.domain.Student;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentRepository extends JpaRepository<Student, Long> {

    interface ClassroomStudentCount {
        Long getClassroomId();
        long getTotal();
    }

    @Query("select s from Student s join fetch s.classroom where s.user.id = :userId")
    Optional<Student> findWithClassroomByUserId(@Param("userId") Long userId);

    @Query("select s from Student s left join fetch s.user where s.classroom.id = :classroomId order by lower(s.name) asc, s.id asc")
    List<Student> findAllByClassroomIdWithUserOrderByName(@Param("classroomId") Long classroomId);

    @Query("select s from Student s join fetch s.classroom c left join fetch s.user where s.id = :studentId and c.teacher.id = :teacherId")
    Optional<Student> findByIdAndTeacherId(@Param("studentId") Long studentId, @Param("teacherId") Long teacherId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Student s join fetch s.classroom c left join fetch s.user where s.id = :studentId and c.teacher.id = :teacherId")
    Optional<Student> findByIdAndTeacherIdForUpdate(@Param("studentId") Long studentId, @Param("teacherId") Long teacherId);

    boolean existsByRa(String ra);

    boolean existsByRaAndIdNot(String ra, Long id);

    Optional<Student> findByClassroomIdAndRa(Long classroomId, String ra);

    Optional<Student> findByRa(String ra);

    @Query("select s.ra from Student s where s.ra in :ras")
    Set<String> findExistingRas(@Param("ras") Collection<String> ras);

    @Query("select s.classroom.id as classroomId, count(s.id) as total from Student s where s.classroom.id in :classroomIds group by s.classroom.id")
    List<ClassroomStudentCount> countByClassroomIds(@Param("classroomIds") Collection<Long> classroomIds);
}
