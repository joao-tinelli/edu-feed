package br.edu.utfpr.edufeed.vlm.service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.edu.utfpr.edufeed.vlm.domain.VlmOutcome;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Cliente REST para a Gemini API ({@code v1beta/models/{model}:generateContent}),
 * seguindo o contrato do experimento (imagem antes do texto, {@code thinkingLevel=minimal}, sem {@code temperature}).
 */
public class GeminiApiProvider implements VlmProvider {

    private static final Pattern RETRY_DURATION_PATTERN =
            Pattern.compile("^(?:(\\d+)h)?(?:(\\d+)m)?(?:(\\d+(?:\\.\\d+)?)s)?$");

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;

    public GeminiApiProvider(RestClient restClient, ObjectMapper objectMapper, String apiKey) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    @Override
    public String providerName() {
        return "gemini";
    }

    @Override
    public VlmResponse generate(VlmRequest request) {
        if (apiKey.isEmpty()) {
            throw new VlmProviderException(
                    providerName(),
                    null,
                    VlmOutcome.CONFIG_ERROR,
                    "GEMINI_API_KEY não configurada para o provedor gemini.",
                    null);
        }

        Map<String, Object> body = buildRequestBody(request);

        try {
            String rawJson = restClient.post()
                    .uri("/v1beta/models/{model}:generateContent", request.model())
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            return parseSuccessResponse(request.model(), rawJson);
        } catch (RestClientResponseException ex) {
            throw mapHttpException(ex);
        } catch (ResourceAccessException ex) {
            throw new VlmProviderException(
                    providerName(),
                    null,
                    VlmOutcome.NETWORK,
                    "Falha de comunicação de rede ao contatar o provedor VLM.",
                    Duration.ofSeconds(30));
        }
    }

    Map<String, Object> buildRequestBody(VlmRequest request) {
        List<Map<String, Object>> parts = new ArrayList<>(2);
        if (request.imageBytes() != null && request.imageBytes().length > 0) {
            Map<String, Object> imagePart = new LinkedHashMap<>();
            imagePart.put("inline_data", Map.of(
                    "mime_type", request.imageMimeType() != null ? request.imageMimeType() : "image/jpeg",
                    "data", Base64.getEncoder().encodeToString(request.imageBytes())));
            if (request.model() != null
                    && request.model().toLowerCase(Locale.ROOT).startsWith("gemini-")) {
                imagePart.put("media_resolution", Map.of("level", "media_resolution_high"));
            }
            parts.add(imagePart);
        }
        parts.add(Map.of("text", request.prompt()));

        Map<String, Object> generationConfig = new LinkedHashMap<>();
        generationConfig.put("maxOutputTokens", 4096);
        generationConfig.put("thinkingConfig", Map.of("thinkingLevel", "minimal"));

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("contents", List.of(Map.of("parts", parts)));
        root.put("generationConfig", generationConfig);
        return root;
    }

    private VlmResponse parseSuccessResponse(String requestedModel, String rawJson) {
        try {
            JsonNode root = objectMapper.readTree(rawJson == null ? "{}" : rawJson);
            StringBuilder textOut = new StringBuilder();
            JsonNode parts = root.path("candidates").path(0).path("content").path("parts");
            if (parts.isArray()) {
                for (JsonNode part : parts) {
                    if (!part.path("thought").asBoolean(false) && part.hasNonNull("text")) {
                        textOut.append(part.get("text").asText());
                    }
                }
            }
            String modelVersion = root.hasNonNull("modelVersion")
                    ? root.get("modelVersion").asText()
                    : requestedModel;
            String responseId = root.hasNonNull("responseId")
                    ? root.get("responseId").asText()
                    : null;
            JsonNode usage = root.path("usageMetadata");
            Integer tokensIn = usage.hasNonNull("promptTokenCount") ? usage.get("promptTokenCount").asInt() : null;
            Integer tokensOut = usage.hasNonNull("candidatesTokenCount")
                    ? usage.get("candidatesTokenCount").asInt()
                    : null;
            Integer tokensThinking = usage.hasNonNull("thoughtsTokenCount")
                    ? usage.get("thoughtsTokenCount").asInt()
                    : null;

            return new VlmResponse(
                    200,
                    providerName(),
                    modelVersion,
                    responseId,
                    textOut.toString(),
                    tokensIn,
                    tokensOut,
                    tokensThinking);
        } catch (Exception ex) {
            throw new VlmProviderException(
                    providerName(),
                    200,
                    VlmOutcome.UNAVAILABLE,
                    "Resposta HTTP 200 do provedor VLM não pôde ser interpretada.",
                    Duration.ofSeconds(30));
        }
    }

    private VlmProviderException mapHttpException(RestClientResponseException ex) {
        int code = ex.getStatusCode().value();
        String body = ex.getResponseBodyAsString();
        if (code == 429) {
            boolean perDay = body != null && body.contains("PerDay");
            Duration retryDelay = perDay ? null : parseRetryDelayOrDefault(body, Duration.ofSeconds(60));
            return new VlmProviderException(
                    providerName(),
                    code,
                    perDay ? VlmOutcome.QUOTA_DAY : VlmOutcome.RATE_LIMITED,
                    perDay ? "Cota diária do modelo esgotada (429 PerDay)." : "Limite de taxa atingido (429).",
                    retryDelay);
        }
        if (code >= 500) {
            return new VlmProviderException(
                    providerName(),
                    code,
                    VlmOutcome.UNAVAILABLE,
                    "Provedor VLM temporariamente indisponível (HTTP " + code + ").",
                    Duration.ofSeconds(30));
        }
        return new VlmProviderException(
                providerName(),
                code,
                VlmOutcome.CONFIG_ERROR,
                "Erro de configuração ou requisição recusada pelo provedor VLM (HTTP " + code + ").",
                null);
    }

    Duration parseRetryDelayOrDefault(String body, Duration fallback) {
        if (body == null || body.isBlank()) {
            return fallback;
        }
        try {
            JsonNode details = objectMapper.readTree(body).path("error").path("details");
            if (details.isArray()) {
                for (JsonNode det : details) {
                    String type = det.path("@type").asText("");
                    if (type.endsWith("RetryInfo") && det.hasNonNull("retryDelay")) {
                        Duration parsed = parseDurationLiteral(det.get("retryDelay").asText());
                        if (parsed != null && !parsed.isZero() && !parsed.isNegative()) {
                            return parsed;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            // Mantém fallback de 60 s se o corpo não for JSON estruturado com RetryInfo
        }
        return fallback;
    }

    static Duration parseDurationLiteral(String literal) {
        if (literal == null) {
            return null;
        }
        String trimmed = literal.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        Matcher m = RETRY_DURATION_PATTERN.matcher(trimmed);
        if (!m.matches()) {
            return null;
        }
        String hGroup = m.group(1);
        String mGroup = m.group(2);
        String sGroup = m.group(3);
        if (hGroup == null && mGroup == null && sGroup == null) {
            return null;
        }
        long totalMillis = 0L;
        if (hGroup != null) {
            totalMillis += Long.parseLong(hGroup) * 3_600_000L;
        }
        if (mGroup != null) {
            totalMillis += Long.parseLong(mGroup) * 60_000L;
        }
        if (sGroup != null) {
            totalMillis += Math.round(Double.parseDouble(sGroup) * 1000.0);
        }
        return Duration.ofMillis(totalMillis);
    }
}
