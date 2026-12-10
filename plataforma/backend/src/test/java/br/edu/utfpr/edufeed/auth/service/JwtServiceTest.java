package br.edu.utfpr.edufeed.auth.service;

import java.time.Duration;
import java.time.Instant;

import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.domain.Role;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String VALID_SECRET = "segredo-de-teste-com-pelo-menos-32-bytes-validos";

    @Test
    void rejectsShortSecret() {
        LoginAttemptServiceTest.MutableClock clock =
                new LoginAttemptServiceTest.MutableClock(Instant.parse("2026-12-10T12:00:00Z"));
        assertThatThrownBy(() -> new JwtService("curto", Duration.ofHours(8), clock))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void issuesAndValidatesTokenUntilExpiration() {
        LoginAttemptServiceTest.MutableClock clock =
                new LoginAttemptServiceTest.MutableClock(Instant.parse("2026-12-10T12:00:00Z"));
        JwtService jwtService = new JwtService(VALID_SECRET, Duration.ofHours(2), clock);

        AppUser user = new AppUser("prof@utfpr.edu.br", "$2a$10$hash", "Docente", Role.TEACHER, clock.instant());
        ReflectionTestUtils.setField(user, "id", 42L);

        String token = jwtService.issueToken(user);
        assertThat(jwtService.parseToken(token))
                .contains(new JwtService.TokenClaims(42L, Role.TEACHER));

        // Token adulterado ou vazio é rejeitado sem exceção
        assertThat(jwtService.parseToken("")).isEmpty();
        assertThat(jwtService.parseToken(token + "x")).isEmpty();

        // Após expiração o token não autentica mais
        clock.advance(Duration.ofHours(2).plusSeconds(1));
        assertThat(jwtService.parseToken(token)).isEmpty();
    }
}
