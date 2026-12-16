package br.edu.utfpr.edufeed.vlm.service;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.vlm.domain.VlmCall;
import br.edu.utfpr.edufeed.vlm.domain.VlmOutcome;
import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;
import br.edu.utfpr.edufeed.vlm.repository.VlmCallRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VlmReadingQuotaAndHttpTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final class MutableClock extends Clock {
        private Instant current;
        private final ZoneId zone;

        private MutableClock(Instant initial, ZoneId zone) {
            this.current = initial;
            this.zone = zone;
        }

        void set(Instant next) {
            this.current = next;
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new MutableClock(current, zone);
        }

        @Override
        public Instant instant() {
            return current;
        }
    }

    @Test
    void simulatedReadingMatchesGabaritoRealForFixtureImagesAndDeterministicForOthers() throws IOException {
        LayoutSpec layoutSpec = new LayoutSpec.LayoutSpecConfig().layoutSpec(objectMapper);
        SimulatedVlmProvider simulated = new SimulatedVlmProvider(objectMapper);
        ReadingVlmOutputParser parser = new ReadingVlmOutputParser(new VlmJsonValidator(objectMapper), layoutSpec);

        JsonNode gabaritoReal = objectMapper.readTree(
                Files.readString(Path.of("src/test/resources/fixtures/imagens/gabarito_real.json")));

        for (String id : List.of("G001_boa", "G002_ruim", "G003_pessima")) {
            byte[] img = Files.readAllBytes(Path.of("src/test/resources/fixtures/imagens/" + id + ".jpg"));
            VlmResponse res = simulated.generate(new VlmRequest(
                    "gemma-4-31b-it", "prompt", img, "image/jpeg", VlmPurpose.READING));
            ReadingVlmOutputParser.ParsedReadingOutput parsed = parser.parse(res.text());

            assertThat(parsed.jsonValid()).isTrue();
            assertThat(parsed.raFormatValid()).isTrue();
            assertThat(parsed.raRead()).isEqualTo(gabaritoReal.get(id).get("ra").asText());

            List<String> expectedClasses = new java.util.ArrayList<>();
            gabaritoReal.get(id).get("classes").forEach(n -> expectedClasses.add(n.asText()));
            List<String> actualPromptClasses = parsed.answers().stream()
                    .map(a -> ReadingVlmOutputParser.mapDomainMarkToPrompt(a.mark()))
                    .toList();
            assertThat(actualPromptClasses).isEqualTo(expectedClasses);
        }

        // Imagem arbitrária gera leitura determinística válida
        byte[] customImg = "imagem-sintetica-qualquer".getBytes(StandardCharsets.UTF_8);
        VlmResponse r1 = simulated.generate(new VlmRequest(
                "gemma-4-31b-it", "prompt", customImg, "image/jpeg", VlmPurpose.READING));
        VlmResponse r2 = simulated.generate(new VlmRequest(
                "gemma-4-31b-it", "prompt", customImg, "image/jpeg", VlmPurpose.READING));
        assertThat(r1.text()).isEqualTo(r2.text());
        assertThat(parser.parse(r1.text()).jsonValid()).isTrue();
    }

    @Test
    void parserPreservesAnswersOnInvalidRaAndRejectsDuplicateQuestions() throws IOException {
        LayoutSpec layoutSpec = new LayoutSpec.LayoutSpecConfig().layoutSpec(objectMapper);
        ReadingVlmOutputParser parser = new ReadingVlmOutputParser(new VlmJsonValidator(objectMapper), layoutSpec);

        String eightDigitRaJson = """
                ```json
                {
                  "ra": "12345678",
                  "ra_confianca": 0.62,
                  "respostas": [
                    {"questao": 1, "marcacao": "A", "confianca": 0.9},
                    {"questao": 2, "marcacao": "BRANCO", "confianca": 0.9},
                    {"questao": 3, "marcacao": "MULTIPLA", "confianca": 0.8},
                    {"questao": 4, "marcacao": "ILEGIVEL", "confianca": 0.5},
                    {"questao": 5, "marcacao": "B", "confianca": 0.9},
                    {"questao": 6, "marcacao": "C", "confianca": 0.9},
                    {"questao": 7, "marcacao": "D", "confianca": 0.9},
                    {"questao": 8, "marcacao": "E", "confianca": 0.9},
                    {"questao": 9, "marcacao": "A", "confianca": 0.9},
                    {"questao": 10, "marcacao": "B", "confianca": 0.9}
                  ]
                }
                ```
                """;
        ReadingVlmOutputParser.ParsedReadingOutput parsed = parser.parse(eightDigitRaJson);
        assertThat(parsed.jsonValid()).isTrue();
        assertThat(parsed.raRead()).isEqualTo("12345678");
        assertThat(parsed.raFormatValid()).isFalse();
        assertThat(parsed.answers()).hasSize(10);
        assertThat(parsed.answers().get(1).mark()).isEqualTo(Mark.BLANK);
        assertThat(parsed.answers().get(2).mark()).isEqualTo(Mark.MULTIPLE);
        assertThat(parsed.answers().get(3).mark()).isEqualTo(Mark.ILLEGIBLE);

        String duplicateQ1Json = eightDigitRaJson.replace("\"questao\": 10", "\"questao\": 1");
        assertThat(parser.parse(duplicateQ1Json).jsonValid()).isFalse();
    }

    @Test
    void ca13_5_quotaLimiterPausesModelUntilPacificMidnightOnPerDayAndAppliesTenPercentMargin() {
        VlmProperties props = new VlmProperties();
        VlmProperties.ModelQuotaConfig cfg = new VlmProperties.ModelQuotaConfig();
        cfg.setRpm(10); // margem 10% -> 9 req/min
        cfg.setTpm(1000); // margem 10% -> 900 tok/min
        cfg.setRpd(100); // margem 10% -> 90 req/dia
        props.setModels(Map.of("gemma-4-31b-it", cfg));

        VlmCallRepository repo = mock(VlmCallRepository.class);
        when(repo.countByModelRequestedAndPacificDayAndHttpStatusIsNotNull(eq("gemma-4-31b-it"), any(LocalDate.class)))
                .thenReturn(0L);

        // 2026-12-16 14:30:00 no horário do Pacífico (PST, UTC-8) -> 22:30:00Z
        Instant initialNow = ZonedDateTime.of(2026, 12, 16, 14, 30, 0, 0, VlmCall.PACIFIC_ZONE).toInstant();
        Instant expectedMidnight = ZonedDateTime.of(2026, 12, 17, 0, 0, 0, 0, VlmCall.PACIFIC_ZONE).toInstant();
        MutableClock clock = new MutableClock(initialNow, ZoneId.of("UTC"));

        VlmQuotaLimiter limiter = new VlmQuotaLimiter(props, repo, clock);

        // Consome 9 slots de RPM (10 * 0.9 = 9); a 10ª tentativa no mesmo minuto é bloqueada
        for (int i = 0; i < 9; i++) {
            assertThat(limiter.tryAcquire("gemma-4-31b-it", 50)).isEmpty();
        }
        assertThat(limiter.tryAcquire("gemma-4-31b-it", 50))
                .contains(initialNow.plusSeconds(60));

        // 429 PerDay pausa o modelo exatamente até a meia-noite de America/Los_Angeles
        Instant pausedUntil = limiter.onQuotaDayExhausted("gemma-4-31b-it");
        assertThat(pausedUntil).isEqualTo(expectedMidnight);
        assertThat(limiter.tryAcquire("gemma-4-31b-it", 50)).contains(expectedMidnight);

        // 1 segundo antes da meia-noite do Pacífico continua pausado
        clock.set(expectedMidnight.minusSeconds(1));
        assertThat(limiter.tryAcquire("gemma-4-31b-it", 50)).contains(expectedMidnight);

        // Na meia-noite exata do Pacífico o modelo volta a ficar disponível
        clock.set(expectedMidnight);
        assertThat(limiter.tryAcquire("gemma-4-31b-it", 50)).isEmpty();
    }

    @Test
    void ca13_8_goldenReadingPromptAndLocalHttpServerVerifiesImageFirstNoTemperatureMinimalThinkingAndRetryDelay()
            throws Exception {
        LayoutSpec layoutSpec = new LayoutSpec.LayoutSpecConfig().layoutSpec(objectMapper);
        PromptTemplateService promptService = new PromptTemplateService();

        String renderedPrompt = promptService.renderResource(
                "leitura_v2.template.txt",
                layoutSpec.readingPromptVariables());
        String expectedGolden = Files.readString(
                Path.of("src/test/resources/fixtures/prompt_leitura_v2_layout_1.2.rendered.txt"),
                StandardCharsets.UTF_8);
        assertThat(renderedPrompt).isEqualTo(expectedGolden);

        AtomicReference<JsonNode> capturedBody = new AtomicReference<>();
        AtomicReference<Integer> nextStatus = new AtomicReference<>(200);
        AtomicReference<String> nextResponseBody = new AtomicReference<>("""
                {
                  "modelVersion": "gemma-4-31b-it-001",
                  "responseId": "r-1",
                  "candidates": [{"content": {"parts": [{"text": "{\\"ok\\":1}"}]}}],
                  "usageMetadata": {"promptTokenCount": 1400, "candidatesTokenCount": 210, "thoughtsTokenCount": 15}
                }
                """);

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1beta/models/gemma-4-31b-it:generateContent", exchange -> {
            byte[] reqBytes = exchange.getRequestBody().readAllBytes();
            capturedBody.set(objectMapper.readTree(reqBytes));
            byte[] respBytes = nextResponseBody.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(nextStatus.get(), respBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(respBytes);
            }
        });
        server.start();

        try {
            int port = server.getAddress().getPort();
            RestClient restClient = RestClient.builder().baseUrl("http://127.0.0.1:" + port).build();
            GeminiApiProvider provider = new GeminiApiProvider(restClient, objectMapper, "chave-teste");

            byte[] img = Files.readAllBytes(Path.of("src/test/resources/fixtures/imagens/G001_boa.jpg"));
            provider.generate(new VlmRequest(
                    "gemma-4-31b-it",
                    renderedPrompt,
                    img,
                    "image/jpeg",
                    VlmPurpose.READING));

            JsonNode sent = capturedBody.get();
            assertThat(sent).isNotNull();
            assertThat(sent.path("generationConfig").has("temperature")).isFalse();
            assertThat(sent.path("generationConfig").path("thinkingConfig").path("thinkingLevel").asText())
                    .isEqualTo("minimal");
            JsonNode parts = sent.path("contents").get(0).path("parts");
            assertThat(parts).hasSize(2);
            assertThat(parts.get(0).has("inline_data")).isTrue();
            assertThat(parts.get(0).has("media_resolution")).isFalse(); // Gemma não envia media_resolution
            assertThat(parts.get(1).path("text").asText()).isEqualTo(renderedPrompt);

            // Testa parsing de RetryInfo.retryDelay com horas, minutos e segundos ("4h54m6s")
            nextStatus.set(429);
            nextResponseBody.set("""
                    {
                      "error": {
                        "code": 429,
                        "message": "Resource exhausted",
                        "details": [
                          {"@type": "type.googleapis.com/google.rpc.RetryInfo", "retryDelay": "4h54m6s"}
                        ]
                      }
                    }
                    """);

            assertThatThrownBy(() -> provider.generate(
                    VlmRequest.textOnly("gemma-4-31b-it", renderedPrompt, VlmPurpose.READING)))
                    .isInstanceOf(VlmProviderException.class)
                    .satisfies(ex -> {
                        VlmProviderException vpe = (VlmProviderException) ex;
                        assertThat(vpe.getOutcome()).isEqualTo(VlmOutcome.RATE_LIMITED);
                        assertThat(vpe.getRetryDelay())
                                .isEqualTo(Duration.ofHours(4).plusMinutes(54).plusSeconds(6));
                    });
        } finally {
            server.stop(0);
        }
    }

    @Test
    void calculatesEquivalentUsdCountingThinkingTokensAsOutput() {
        VlmProperties props = new VlmProperties();
        VlmProperties.ModelPriceConfig price = new VlmProperties.ModelPriceConfig();
        price.setInput(new BigDecimal("0.10"));   // US$ 0,10 / 1M tokens
        price.setOutput(new BigDecimal("0.40"));  // US$ 0,40 / 1M tokens
        props.setPrices(Map.of("gemini-3.5-flash-lite", price));

        VlmCostCalculator calc = new VlmCostCalculator(props);

        // 2000 * 0.10 / 1e6 + (300 + 200) * 0.40 / 1e6 = 0.000200 + 0.000200 = 0.000400
        assertThat(calc.calculateEquivalentUsd("gemini-3.5-flash-lite", 2000, 300, 200))
                .isEqualByComparingTo("0.000400");
        assertThat(calc.calculateEquivalentUsd("gemma-4-31b-it", 2000, 300, 200)).isNull();
    }
}
