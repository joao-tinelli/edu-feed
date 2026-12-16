package br.edu.utfpr.edufeed.vlm.service;

import java.nio.charset.StandardCharsets;

import br.edu.utfpr.edufeed.vlm.domain.VlmOutcome;
import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiAndSimulatedProviderTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void simulatedProviderProducesValidJustificationDraftAndSupportsScriptedQueue() {
        SimulatedVlmProvider simulated = new SimulatedVlmProvider(objectMapper);
        VlmJsonValidator validator = new VlmJsonValidator(objectMapper);

        VlmResponse response = simulated.generate(VlmRequest.textOnly(
                "gemma-4-31b-it",
                "Enunciado: X\nAlternativa correta: C\nAlternativas:\nA) 1",
                VlmPurpose.JUSTIFICATION_DRAFT));

        assertThat(response.httpStatus()).isEqualTo(200);
        assertThat(response.providerName()).isEqualTo("simulated");
        JsonNode valid = validator.extractAndValidate(response.text(), "esquema_justificativas.json").orElseThrow();
        assertThat(valid.path("justificativas").path("C").asText())
                .startsWith("A alternativa está correta porque");
        assertThat(valid.path("justificativas").path("A").asText())
                .startsWith("A alternativa está errada porque");

        simulated.enqueueRawOutput("nao-e-json");
        assertThat(simulated.generate(VlmRequest.textOnly("gemma-4-31b-it", "p", VlmPurpose.JUSTIFICATION_DRAFT)).text())
                .isEqualTo("nao-e-json");

        simulated.enqueueFailure(new VlmProviderException(
                "simulated", 503, VlmOutcome.UNAVAILABLE, "Indisponível", null));
        assertThatThrownBy(() -> simulated.generate(
                VlmRequest.textOnly("gemma-4-31b-it", "p", VlmPurpose.JUSTIFICATION_DRAFT)))
                .isInstanceOf(VlmProviderException.class)
                .extracting(ex -> ((VlmProviderException) ex).getOutcome())
                .isEqualTo(VlmOutcome.UNAVAILABLE);
    }

    @Test
    void geminiProviderSendsImageBeforeTextWithoutTemperatureAndParsesNonThoughtParts() throws Exception {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://vlm.example.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiApiProvider provider = new GeminiApiProvider(builder.build(), objectMapper, "chave-falsa-teste");

        String apiResponse = """
                {
                  "modelVersion": "gemini-3.5-flash-lite-001",
                  "responseId": "resp-123",
                  "candidates": [{
                    "content": {
                      "parts": [
                        {"thought": true, "text": "raciocinio interno ignorado"},
                        {"text": "{\\"ok\\":true}"}
                      ]
                    }
                  }],
                  "usageMetadata": {
                    "promptTokenCount": 420,
                    "candidatesTokenCount": 85,
                    "thoughtsTokenCount": 12
                  }
                }
                """;

        server.expect(requestTo("https://vlm.example.test/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "chave-falsa-teste"))
                .andExpect(request -> {
                    JsonNode sent = objectMapper.readTree(request.getBody().toString());
                    assertThat(sent.path("generationConfig").has("temperature")).isFalse();
                    assertThat(sent.path("generationConfig").path("thinkingConfig").path("thinkingLevel").asText())
                            .isEqualTo("minimal");
                    JsonNode parts = sent.path("contents").path(0).path("parts");
                    assertThat(parts).hasSize(2);
                    assertThat(parts.get(0).has("inline_data")).isTrue();
                    assertThat(parts.get(0).path("media_resolution").path("level").asText())
                            .isEqualTo("media_resolution_high");
                    assertThat(parts.get(1).path("text").asText()).isEqualTo("Prompt de teste");
                })
                .andRespond(withSuccess(apiResponse, MediaType.APPLICATION_JSON));

        VlmResponse res = provider.generate(new VlmRequest(
                "gemini-3.5-flash-lite",
                "Prompt de teste",
                "jpeg-bytes".getBytes(StandardCharsets.UTF_8),
                "image/jpeg",
                VlmPurpose.READING));

        server.verify();
        assertThat(res.text()).isEqualTo("{\"ok\":true}");
        assertThat(res.modelVersion()).isEqualTo("gemini-3.5-flash-lite-001");
        assertThat(res.responseId()).isEqualTo("resp-123");
        assertThat(res.tokensIn()).isEqualTo(420);
        assertThat(res.tokensOut()).isEqualTo(85);
        assertThat(res.tokensThinking()).isEqualTo(12);
    }

    @Test
    void geminiProviderMapsMissingKey503429PerDayAnd400() {
        GeminiApiProvider withoutKey = new GeminiApiProvider(RestClient.create(), objectMapper, "");
        assertThatThrownBy(() -> withoutKey.generate(
                VlmRequest.textOnly("gemma-4-31b-it", "oi", VlmPurpose.JUSTIFICATION_DRAFT)))
                .isInstanceOf(VlmProviderException.class)
                .extracting(ex -> ((VlmProviderException) ex).getOutcome())
                .isEqualTo(VlmOutcome.CONFIG_ERROR);

        RestClient.Builder builder = RestClient.builder().baseUrl("https://vlm.example.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiApiProvider provider = new GeminiApiProvider(builder.build(), objectMapper, "chave-falsa");

        server.expect(requestTo("https://vlm.example.test/v1beta/models/gemma-4-31b-it:generateContent"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE).body("{\"error\":\"overloaded\"}"));
        server.expect(requestTo("https://vlm.example.test/v1beta/models/gemma-4-31b-it:generateContent"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                        .body("{\"error\":\"GenerateRequestsPerDayPerProjectPerModel\"}"));
        server.expect(requestTo("https://vlm.example.test/v1beta/models/gemma-4-31b-it:generateContent"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).body("{\"error\":\"invalid\"}"));

        assertThatThrownBy(() -> provider.generate(
                VlmRequest.textOnly("gemma-4-31b-it", "oi", VlmPurpose.JUSTIFICATION_DRAFT)))
                .isInstanceOf(VlmProviderException.class)
                .extracting(ex -> ((VlmProviderException) ex).getOutcome())
                .isEqualTo(VlmOutcome.UNAVAILABLE);

        assertThatThrownBy(() -> provider.generate(
                VlmRequest.textOnly("gemma-4-31b-it", "oi", VlmPurpose.JUSTIFICATION_DRAFT)))
                .isInstanceOf(VlmProviderException.class)
                .extracting(ex -> ((VlmProviderException) ex).getOutcome())
                .isEqualTo(VlmOutcome.QUOTA_DAY);

        assertThatThrownBy(() -> provider.generate(
                VlmRequest.textOnly("gemma-4-31b-it", "oi", VlmPurpose.JUSTIFICATION_DRAFT)))
                .isInstanceOf(VlmProviderException.class)
                .extracting(ex -> ((VlmProviderException) ex).getOutcome())
                .isEqualTo(VlmOutcome.CONFIG_ERROR);

        server.verify();
    }
}
