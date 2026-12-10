package br.edu.utfpr.edufeed.classroom.repository;

import java.util.List;
import java.util.Optional;

import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassroomRepository extends JpaRepository<Classroom, Long> {

    List<Classroom> findAllByTeacherIdOrderByCreatedAtDescIdDesc(Long teacherId);

    Optional<Classroom> findByIdAndTeacherId(Long id, Long teacherId);

    boolean existsByTeacherIdAndNameIgnoreCaseAndTermIgnoreCase(Long teacherId, String name, String term);

    boolean existsByTeacherIdAndNameIgnoreCaseAndTermIgnoreCaseAndIdNot(
            Long teacherId, String name, String term, Long id);
}
