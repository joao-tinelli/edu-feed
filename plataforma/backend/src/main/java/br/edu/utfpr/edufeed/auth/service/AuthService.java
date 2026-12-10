package br.edu.utfpr.edufeed.auth.service;

import java.time.Clock;
import java.time.Instant;
import java.util.regex.Pattern;

import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.domain.Invite;
import br.edu.utfpr.edufeed.auth.domain.Role;
import br.edu.utfpr.edufeed.auth.repository.AppUserRepository;
import br.edu.utfpr.edufeed.auth.repository.InviteRepository;
import br.edu.utfpr.edufeed.auth.web.AuthResponse;
import br.edu.utfpr.edufeed.auth.web.LoginRequest;
import br.edu.utfpr.edufeed.auth.web.MeResponse;
import br.edu.utfpr.edufeed.auth.web.RegisterRequest;
import br.edu.utfpr.edufeed.auth.web.StudentProfileDto;
import br.edu.utfpr.edufeed.classroom.domain.Student;
import br.edu.utfpr.edufeed.classroom.repository.StudentRepository;
import br.edu.utfpr.edufeed.common.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Pattern PASSWORD_POLICY = Pattern.compile("^(?=.*[\\p{L}])(?=.*\\d).{8,128}$");

    private final AppUserRepository userRepository;
    private final InviteRepository inviteRepository;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;
    private final Clock clock;
    private final String dummyPasswordHash;

    public AuthService(
            AppUserRepository userRepository,
            InviteRepository inviteRepository,
            StudentRepository studentRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            LoginAttemptService loginAttemptService,
            Clock clock) {
        this.userRepository = userRepository;
        this.inviteRepository = inviteRepository;
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.loginAttemptService = loginAttemptService;
        this.clock = clock;
        this.dummyPasswordHash = passwordEncoder.encode("edufeed-constant-time-placeholder");
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = AppUser.normalizeEmail(request.email());
        loginAttemptService.ensureNotLocked(email);

        AppUser user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            passwordEncoder.matches(request.password(), dummyPasswordHash);
            loginAttemptService.recordFailure(email);
            throw invalidCredentials();
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            loginAttemptService.recordFailure(email);
            throw invalidCredentials();
        }

        if (!user.isActive()) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "USER_INACTIVE",
                    "Conta inativa",
                    "Sua conta está desativada. Procure o administrador.");
        }

        loginAttemptService.recordSuccess(email);
        return new AuthResponse(jwtService.issueToken(user), buildMeResponse(user));
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request.password() == null || !PASSWORD_POLICY.matcher(request.password()).matches()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "WEAK_PASSWORD",
                    "Senha inválida",
                    "A senha deve ter pelo menos 8 caracteres, incluindo letra e número.");
        }

        String code = InviteService.normalizeCode(request.code());
        Invite invite = inviteRepository.findByCodeForUpdate(code)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "INVITE_NOT_FOUND",
                        "Convite não encontrado",
                        "Código de convite inválido."));

        Instant now = clock.instant();
        InviteService.validateUsable(invite, now);

        String email = AppUser.normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "EMAIL_ALREADY_EXISTS",
                    "E-mail já cadastrado",
                    "Já existe uma conta cadastrada com este e-mail.");
        }

        Student student = invite.getStudent();
        if (invite.getRole() == Role.STUDENT) {
            if (student == null || student.getUser() != null) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "STUDENT_ALREADY_LINKED",
                        "Aluno já vinculado",
                        "Este aluno já possui uma conta vinculada.");
            }
        }

        AppUser newUser = new AppUser(
                email,
                passwordEncoder.encode(request.password()),
                request.name().trim(),
                invite.getRole(),
                now);
        AppUser savedUser = userRepository.save(newUser);

        if (invite.getRole() == Role.STUDENT && student != null) {
            student.setUser(savedUser);
        }
        invite.markUsed(savedUser, now);

        return new AuthResponse(jwtService.issueToken(savedUser), buildMeResponse(savedUser));
    }

    @Transactional(readOnly = true)
    public MeResponse getMe(Long userId) {
        AppUser user = userRepository.findById(userId)
                .filter(AppUser::isActive)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED,
                        "UNAUTHORIZED",
                        "Não autenticado",
                        "Sessão inválida ou conta inativa."));
        return buildMeResponse(user);
    }

    private MeResponse buildMeResponse(AppUser user) {
        StudentProfileDto studentProfile = null;
        if (user.getRole() == Role.STUDENT) {
            studentProfile = studentRepository.findWithClassroomByUserId(user.getId())
                    .map(s -> new StudentProfileDto(
                            s.getId(),
                            s.getName(),
                            s.getRa(),
                            s.getClassroom().getId(),
                            s.getClassroom().getName(),
                            s.getClassroom().getTerm()))
                    .orElse(null);
        }
        return new MeResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(), studentProfile);
    }

    private static ApiException invalidCredentials() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS",
                "Falha na autenticação",
                "E-mail ou senha incorretos.");
    }
}
