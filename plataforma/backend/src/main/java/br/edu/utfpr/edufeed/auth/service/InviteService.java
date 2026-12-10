package br.edu.utfpr.edufeed.auth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.domain.Invite;
import br.edu.utfpr.edufeed.auth.domain.Role;
import br.edu.utfpr.edufeed.auth.repository.AppUserRepository;
import br.edu.utfpr.edufeed.auth.repository.InviteRepository;
import br.edu.utfpr.edufeed.auth.web.InviteDto;
import br.edu.utfpr.edufeed.auth.web.InvitePreviewDto;
import br.edu.utfpr.edufeed.classroom.domain.Student;
import br.edu.utfpr.edufeed.common.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InviteService {

    public static final Duration DEFAULT_VALIDITY = Duration.ofDays(30);

    private final InviteRepository inviteRepository;
    private final AppUserRepository userRepository;
    private final InviteCodeGenerator codeGenerator;
    private final Clock clock;

    public InviteService(
            InviteRepository inviteRepository,
            AppUserRepository userRepository,
            InviteCodeGenerator codeGenerator,
            Clock clock) {
        this.inviteRepository = inviteRepository;
        this.userRepository = userRepository;
        this.codeGenerator = codeGenerator;
        this.clock = clock;
    }

    @Transactional
    public InviteDto createTeacherInvite(Long adminUserId) {
        AppUser admin = userRepository.findById(adminUserId)
                .filter(u -> u.isActive() && u.getRole() == Role.ADMIN)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.FORBIDDEN,
                        "FORBIDDEN",
                        "Acesso negado",
                        "Apenas administradores ativos podem emitir convites de professor."));
        Instant now = clock.instant();
        String code = codeGenerator.generateUniqueCode(inviteRepository::existsByCode);
        Invite invite = Invite.forTeacher(code, admin, now.plus(DEFAULT_VALIDITY), now);
        Invite saved = inviteRepository.save(invite);
        return toDto(saved, now);
    }

    @Transactional(readOnly = true)
    public List<InviteDto> listTeacherInvites() {
        Instant now = clock.instant();
        return inviteRepository.findAllByRoleOrderByCreatedAtDesc(Role.TEACHER).stream()
                .map(invite -> toDto(invite, now))
                .toList();
    }

    @Transactional(readOnly = true)
    public InvitePreviewDto inspectInviteCode(String rawCode) {
        String code = normalizeCode(rawCode);
        Invite invite = inviteRepository.findWithDetailsByCode(code)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "INVITE_NOT_FOUND",
                        "Convite não encontrado",
                        "Código de convite inválido."));

        Instant now = clock.instant();
        validateUsable(invite, now);

        Student student = invite.getStudent();
        String studentName = student != null ? student.getName() : null;
        String classroomName = student != null ? student.getClassroom().getName() : null;
        String classroomTerm = student != null ? student.getClassroom().getTerm() : null;

        return new InvitePreviewDto(
                invite.getCode(),
                invite.getRole(),
                invite.getExpiresAt(),
                studentName,
                classroomName,
                classroomTerm);
    }

    public static String normalizeCode(String rawCode) {
        return rawCode == null ? "" : rawCode.trim().toUpperCase(Locale.ROOT);
    }

    public static void validateUsable(Invite invite, Instant now) {
        if (invite.getUsedAt() != null) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "INVITE_ALREADY_USED",
                    "Convite já utilizado",
                    "Este código de convite já foi utilizado.");
        }
        if (invite.getRevokedAt() != null || !invite.getExpiresAt().isAfter(now)) {
            throw new ApiException(
                    HttpStatus.GONE,
                    "INVITE_EXPIRED",
                    "Convite expirado",
                    "Este código de convite expirou. Solicite um novo convite.");
        }
    }

    private InviteDto toDto(Invite invite, Instant now) {
        AppUser usedBy = invite.getUsedBy();
        return new InviteDto(
                invite.getId(),
                invite.getCode(),
                invite.getRole(),
                invite.statusAt(now),
                invite.getCreatedAt(),
                invite.getExpiresAt(),
                invite.getUsedAt(),
                usedBy != null ? usedBy.getName() : null,
                usedBy != null ? usedBy.getEmail() : null);
    }
}
