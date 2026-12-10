package br.edu.utfpr.edufeed.auth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import br.edu.utfpr.edufeed.common.web.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginAttemptServiceTest {

    static final class MutableClock extends Clock {
        private Instant instant;

        MutableClock(Instant initial) {
            this.instant = initial;
        }

        void advance(Duration delta) {
            this.instant = this.instant.plus(delta);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }

    @Test
    void ca10_7_fiveConsecutiveFailuresLockEmailForFiveMinutesAndUnlockAfterwards() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-10T12:00:00Z"));
        LoginAttemptService service = new LoginAttemptService(clock);

        for (int i = 1; i <= 4; i++) {
            service.recordFailure("Docente@UTFPR.edu.br");
            assertThatCode(() -> service.ensureNotLocked("docente@utfpr.edu.br")).doesNotThrowAnyException();
        }

        // 5ª falha seguida dispara bloqueio de 5 minutos
        service.recordFailure("docente@utfpr.edu.br");

        assertThatThrownBy(() -> service.ensureNotLocked("DOCENTE@utfpr.edu.br"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    org.assertj.core.api.Assertions.assertThat(apiEx.getStatus())
                            .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                    org.assertj.core.api.Assertions.assertThat(apiEx.getCode()).isEqualTo("LOGIN_LOCKED");
                });

        // Aos 4m59s ainda bloqueado
        clock.advance(Duration.ofMinutes(4).plusSeconds(59));
        assertThatThrownBy(() -> service.ensureNotLocked("docente@utfpr.edu.br"))
                .isInstanceOf(ApiException.class);

        // Outro e-mail não é afetado
        assertThatCode(() -> service.ensureNotLocked("outro@utfpr.edu.br")).doesNotThrowAnyException();

        // Aos 5m00s o bloqueio expira
        clock.advance(Duration.ofSeconds(1));
        assertThatCode(() -> service.ensureNotLocked("docente@utfpr.edu.br")).doesNotThrowAnyException();
    }

    @Test
    void successfulLoginResetsFailureCount() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-10T12:00:00Z"));
        LoginAttemptService service = new LoginAttemptService(clock);

        for (int i = 0; i < 4; i++) {
            service.recordFailure("aluno@utfpr.edu.br");
        }
        service.recordSuccess("aluno@utfpr.edu.br");

        for (int i = 0; i < 4; i++) {
            service.recordFailure("aluno@utfpr.edu.br");
        }
        assertThatCode(() -> service.ensureNotLocked("aluno@utfpr.edu.br")).doesNotThrowAnyException();
    }
}
