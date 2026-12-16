package br.edu.utfpr.edufeed.vlm.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(VlmProperties.class)
public class VlmConfig {

    @Bean
    public SimulatedVlmProvider simulatedVlmProvider(ObjectMapper objectMapper) {
        return new SimulatedVlmProvider(objectMapper);
    }

    @Bean
    public GeminiApiProvider geminiApiProvider(
            ObjectMapper objectMapper,
            @Value("${edufeed.vlm.base-url:https://generativelanguage.googleapis.com}") String baseUrl,
            @Value("${edufeed.vlm.gemini-api-key:}") String apiKey) {
        RestClient client = RestClient.builder().baseUrl(baseUrl).build();
        return new GeminiApiProvider(client, objectMapper, apiKey);
    }

    @Bean
    @Primary
    public VlmProvider activeVlmProvider(
            @Value("${edufeed.vlm.provider:gemini}") String provider,
            SimulatedVlmProvider simulated,
            GeminiApiProvider gemini) {
        if ("simulated".equalsIgnoreCase(provider.trim())) {
            return simulated;
        }
        if ("gemini".equalsIgnoreCase(provider.trim())) {
            return gemini;
        }
        throw new IllegalStateException("Valor inválido para VLM_PROVIDER: " + provider);
    }
}
