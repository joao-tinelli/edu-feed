package br.edu.utfpr.edufeed.auth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.common.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Controla falhas consecutivas de login por e-mail: 5 erros seguidos bloqueiam novas tentativas por 5 minutos.
 */
@Service
public class LoginAttemptService {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(5);

    private record AttemptState(int consecutiveFailures, Instant lockedUntil) {
    }

    private final Clock clock;
    private final ConcurrentHashMap<String, AttemptState> attemptsByEmail = new ConcurrentHashMap<>();

    public LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    public void ensureNotLocked(String rawEmail) {
        String email = AppUser.normalizeEmail(rawEmail);
        Instant now = clock.instant();
        AttemptState state = attemptsByEmail.get(email);
        if (state == null || state.lockedUntil() == null) {
            return;
        }
        if (now.isBefore(state.lockedUntil())) {
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "LOGIN_LOCKED",
                    "Login temporariamente bloqueado",
                    "Muitas tentativas malsucedidas. Aguarde 5 minutos antes de tentar novamente.");
        }
        attemptsByEmail.remove(email, state);
    }

    public void recordFailure(String rawEmail) {
        String email = AppUser.normalizeEmail(rawEmail);
        Instant now = clock.instant();
        attemptsByEmail.compute(email, (key, current) -> {
            int baseFailures = 0;
            if (current != null) {
                if (current.lockedUntil() != null && now.isBefore(current.lockedUntil())) {
                    return current;
                }
                if (current.lockedUntil() == null) {
                    baseFailures = current.consecutiveFailures();
                }
            }
            int updated = baseFailures + 1;
            if (updated >= MAX_FAILED_ATTEMPTS) {
                return new AttemptState(0, now.plus(LOCK_DURATION));
            }
            return new AttemptState(updated, null);
        });
    }

    public void recordSuccess(String rawEmail) {
        attemptsByEmail.remove(AppUser.normalizeEmail(rawEmail));
    }

    public void clearAll() {
        attemptsByEmail.clear();
    }
}
