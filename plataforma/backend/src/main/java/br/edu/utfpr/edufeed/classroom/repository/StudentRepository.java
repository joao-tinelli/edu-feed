package br.edu.utfpr.edufeed.classroom.repository;

import java.util.Optional;

import br.edu.utfpr.edufeed.classroom.domain.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentRepository extends JpaRepository<Student, Long> {

    @Query("select s from Student s join fetch s.classroom where s.user.id = :userId")
    Optional<Student> findWithClassroomByUserId(@Param("userId") Long userId);
}
