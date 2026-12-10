package br.edu.utfpr.edufeed.classroom.repository;

import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassroomRepository extends JpaRepository<Classroom, Long> {
}
