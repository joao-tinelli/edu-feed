package br.edu.utfpr.edufeed.vlm.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import br.edu.utfpr.edufeed.vlm.domain.VlmCall;
import br.edu.utfpr.edufeed.vlm.repository.VlmCallRepository;
import org.springframework.stereotype.Service;

/**
 * Limitador de cota por modelo com margem de 10% sobre RPM, TPM e RPD (cotas em {@code application.yml} / {@code layout_1.2.json}),
 * contagem diária no banco pelo horário do Pacífico ({@code America/Los_Angeles}) e pausa até a meia-noite do Pacífico
 * em {@code 429 PerDay} (CA-13.5).
 */
@Service
public class VlmQuotaLimiter {

    public static final double SAFETY_MARGIN = 0.10;
    private static final Duration MINUTE_WINDOW = Duration.ofSeconds(60);

    private record TokenSlot(Instant timestamp, int tokens) {
    }

    private static final class ModelWindow {
        private final Deque<Instant> requests = new ArrayDeque<>();
        private final Deque<TokenSlot> tokenSlots = new ArrayDeque<>();
        private Instant pausedUntil;
    }

    private final VlmProperties properties;
    private final VlmCallRepository vlmCallRepository;
    private final Clock clock;
    private final ConcurrentHashMap<String, ModelWindow> windows = new ConcurrentHashMap<>();

    public VlmQuotaLimiter(
            VlmProperties properties,
            VlmCallRepository vlmCallRepository,
            Clock clock) {
        this.properties = properties;
        this.vlmCallRepository = vlmCallRepository;
        this.clock = clock;
    }

    public Optional<Instant> tryAcquire(String model, int estimatedTokens) {
        Instant now = clock.instant();
        ModelWindow window = windows.computeIfAbsent(model, k -> new ModelWindow());

        synchronized (window) {
            if (window.pausedUntil != null) {
                if (now.isBefore(window.pausedUntil)) {
                    return Optional.of(window.pausedUntil);
                }
                window.pausedUntil = null;
            }

            VlmProperties.ModelQuotaConfig cfg = properties.getModels().get(model);
            if (cfg == null) {
                return Optional.empty();
            }

            int effectiveRpm = applyMargin(cfg.getRpm());
            int effectiveTpm = applyMargin(cfg.getTpm());
            int effectiveRpd = applyMargin(cfg.getRpd());

            LocalDate pacificToday = LocalDate.ofInstant(now, VlmCall.PACIFIC_ZONE);
            long usedToday = vlmCallRepository.countByModelRequestedAndPacificDayAndHttpStatusIsNotNull(
                    model,
                    pacificToday);
            if (usedToday >= effectiveRpd) {
                Instant midnight = nextPacificMidnight(now);
                window.pausedUntil = midnight;
                return Optional.of(midnight);
            }

            evictExpired(window, now);

            if (window.requests.size() >= effectiveRpm) {
                Instant oldest = window.requests.peekFirst();
                return Optional.of(oldest.plus(MINUTE_WINDOW));
            }

            int tokensInWindow = window.tokenSlots.stream().mapToInt(TokenSlot::tokens).sum();
            int safeEstimate = Math.max(0, estimatedTokens);
            if (!window.tokenSlots.isEmpty() && tokensInWindow + safeEstimate > effectiveTpm) {
                Instant oldestToken = window.tokenSlots.peekFirst().timestamp();
                return Optional.of(oldestToken.plus(MINUTE_WINDOW));
            }

            window.requests.addLast(now);
            window.tokenSlots.addLast(new TokenSlot(now, safeEstimate));
            return Optional.empty();
        }
    }

    public void recordActualTokens(
            String model,
            int previouslyEstimated,
            Integer tokensIn,
            Integer tokensOut,
            Integer tokensThinking) {
        int actual = (tokensIn != null ? tokensIn : 0)
                + (tokensOut != null ? tokensOut : 0)
                + (tokensThinking != null ? tokensThinking : 0);
        int delta = actual - Math.max(0, previouslyEstimated);
        if (delta <= 0) {
            return;
        }
        ModelWindow window = windows.computeIfAbsent(model, k -> new ModelWindow());
        synchronized (window) {
            window.tokenSlots.addLast(new TokenSlot(clock.instant(), delta));
        }
    }

    public Instant onQuotaDayExhausted(String model) {
        Instant midnight = nextPacificMidnight(clock.instant());
        ModelWindow window = windows.computeIfAbsent(model, k -> new ModelWindow());
        synchronized (window) {
            if (window.pausedUntil == null || midnight.isAfter(window.pausedUntil)) {
                window.pausedUntil = midnight;
            }
            return window.pausedUntil;
        }
    }

    public Instant onRateLimited(String model, Duration retryDelay) {
        Duration effectiveDelay = (retryDelay == null || retryDelay.isZero() || retryDelay.isNegative())
                ? Duration.ofSeconds(60)
                : retryDelay;
        Instant resumeAt = clock.instant().plus(effectiveDelay);
        ModelWindow window = windows.computeIfAbsent(model, k -> new ModelWindow());
        synchronized (window) {
            if (window.pausedUntil == null || resumeAt.isAfter(window.pausedUntil)) {
                window.pausedUntil = resumeAt;
            }
            return window.pausedUntil;
        }
    }

    public Optional<Instant> getPausedUntil(String model) {
        ModelWindow window = windows.get(model);
        if (window == null) {
            return Optional.empty();
        }
        Instant now = clock.instant();
        synchronized (window) {
            if (window.pausedUntil != null && now.isBefore(window.pausedUntil)) {
                return Optional.of(window.pausedUntil);
            }
            return Optional.empty();
        }
    }

    public void resetAll() {
        windows.clear();
    }

    public static Instant nextPacificMidnight(Instant now) {
        ZonedDateTime pacificNow = ZonedDateTime.ofInstant(now, VlmCall.PACIFIC_ZONE);
        return pacificNow.toLocalDate().plusDays(1).atStartOfDay(VlmCall.PACIFIC_ZONE).toInstant();
    }

    public static int applyMargin(int rawQuota) {
        return Math.max(1, (int) Math.floor(rawQuota * (1.0 - SAFETY_MARGIN)));
    }

    private static void evictExpired(ModelWindow window, Instant now) {
        Instant cutoff = now.minus(MINUTE_WINDOW);
        while (!window.requests.isEmpty() && !window.requests.peekFirst().isAfter(cutoff)) {
            window.requests.pollFirst();
        }
        while (!window.tokenSlots.isEmpty() && !window.tokenSlots.peekFirst().timestamp().isAfter(cutoff)) {
            window.tokenSlots.pollFirst();
        }
    }
}
