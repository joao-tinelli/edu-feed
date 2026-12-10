package br.edu.utfpr.edufeed.auth.domain;

import java.time.Duration;
import java.time.Instant;

import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import br.edu.utfpr.edufeed.classroom.domain.Student;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuthDomainTest {

    @Test
    void appUserNormalizesEmailAndTracksActiveFlag() {
        Instant now = Instant.parse("2026-12-10T12:00:00Z");
        AppUser user = new AppUser("  Prof.Silva@UTFPR.edu.br ", "$2a$10$hash", "  Prof. Silva  ", Role.TEACHER, now);

        assertThat(user.getEmail()).isEqualTo("prof.silva@utfpr.edu.br");
        assertThat(user.getName()).isEqualTo("Prof. Silva");
        assertThat(user.getRole()).isEqualTo(Role.TEACHER);
        assertThat(user.isActive()).isTrue();
        assertThat(user.getCreatedAt()).isEqualTo(now);

        user.setActive(false);
        assertThat(user.isActive()).isFalse();
    }

    @Test
    void inviteStatusTransitionsBetweenPendingUsedExpiredAndRevoked() {
        Instant now = Instant.parse("2026-12-10T12:00:00Z");
        AppUser admin = new AppUser("admin@utfpr.edu.br", "$2a$10$hash", "Admin", Role.ADMIN, now);
        AppUser teacher = new AppUser("docente@utfpr.edu.br", "$2a$10$hash", "Docente", Role.TEACHER, now);

        Invite pending = Invite.forTeacher("ABCDEFGHJKMN", admin, now.plus(Duration.ofDays(30)), now);
        assertThat(pending.statusAt(now)).isEqualTo(InviteStatus.PENDING);
        assertThat(pending.statusAt(now.plus(Duration.ofDays(31)))).isEqualTo(InviteStatus.EXPIRED);

        pending.markUsed(teacher, now.plusSeconds(60));
        assertThat(pending.statusAt(now.plus(Duration.ofDays(31)))).isEqualTo(InviteStatus.USED);
        assertThat(pending.getUsedBy()).isEqualTo(teacher);

        Classroom classroom = new Classroom(teacher, " Algoritmos ", " 2027/1 ", now);
        classroom.setName("Algoritmos 1");
        classroom.setTerm("2027/2");
        Student student = new Student(classroom, " Maria ", " 1234567 ", now);
        student.setName("Maria Souza");
        student.setRa("7654321");

        Invite studentInvite = Invite.forStudent("PQRSTUVWXYZ2", teacher, student, now.plus(Duration.ofDays(30)), now);
        assertThat(studentInvite.getRole()).isEqualTo(Role.STUDENT);
        assertThat(studentInvite.getStudent()).isEqualTo(student);
        assertThat(studentInvite.statusAt(now)).isEqualTo(InviteStatus.PENDING);

        studentInvite.revoke(now.plusSeconds(10));
        assertThat(studentInvite.statusAt(now.plusSeconds(20))).isEqualTo(InviteStatus.EXPIRED);
        assertThat(studentInvite.getRevokedAt()).isNotNull();
    }
}
