package br.edu.utfpr.edufeed.auth.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import br.edu.utfpr.edufeed.auth.domain.Invite;
import br.edu.utfpr.edufeed.auth.domain.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InviteRepository extends JpaRepository<Invite, Long> {

    boolean existsByCode(String code);

    @Query("select i from Invite i left join fetch i.student s left join fetch s.classroom where i.code = :code")
    Optional<Invite> findWithDetailsByCode(@Param("code") String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invite i left join fetch i.student s left join fetch s.classroom where i.code = :code")
    Optional<Invite> findByCodeForUpdate(@Param("code") String code);

    @Query("select i from Invite i left join fetch i.usedBy where i.role = :role order by i.createdAt desc, i.id desc")
    List<Invite> findAllByRoleOrderByCreatedAtDesc(@Param("role") Role role);

    @Query("""
            select i from Invite i
            where i.student.id = :studentId
              and i.usedAt is null
              and i.revokedAt is null
            """)
    List<Invite> findUnusedUnrevokedByStudentId(@Param("studentId") Long studentId);

    @Query("""
            select i from Invite i
            where i.student.id in :studentIds
              and i.usedAt is null
              and i.revokedAt is null
              and i.expiresAt > :now
            order by i.createdAt desc, i.id desc
            """)
    List<Invite> findActivePendingByStudentIds(
            @Param("studentIds") Collection<Long> studentIds,
            @Param("now") Instant now);
}
