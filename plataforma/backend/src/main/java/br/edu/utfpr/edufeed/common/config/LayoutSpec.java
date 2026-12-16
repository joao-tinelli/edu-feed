package br.edu.utfpr.edufeed.common.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

/**
 * Configuração central do layout da folha carregada de {@code classpath:fixtures/layout_1.2.json}.
 */
public record LayoutSpec(
        String layoutVersion,
        int questionCount,
        List<String> options,
        int raDigits,
        double reviewConfidenceThreshold,
        Map<String, String> readingPromptVariables
) {

    @Configuration
    public static class LayoutSpecConfig {

        @Bean
        public LayoutSpec layoutSpec(ObjectMapper objectMapper) throws IOException {
            ClassPathResource resource = new ClassPathResource("fixtures/layout_1.2.json");
            try (InputStream in = resource.getInputStream()) {
                JsonNode root = objectMapper.readTree(in);
                String version = root.get("versao_layout").asText();
                int questions = root.get("n_questoes").asInt();
                int raDigits = root.get("n_digitos_ra").asInt();
                double threshold = root.get("limiar_confianca_revisao").asDouble();

                List<String> opts = new ArrayList<>();
                for (JsonNode item : root.get("alternativas")) {
                    opts.add(item.asText());
                }

                Map<String, String> promptVars = new LinkedHashMap<>();
                JsonNode varsNode = root.get("variaveis_prompt_leitura");
                varsNode.fields().forEachRemaining(e -> promptVars.put(
                        e.getKey(),
                        e.getValue().isTextual() ? e.getValue().asText() : e.getValue().toString()));

                return new LayoutSpec(
                        version,
                        questions,
                        List.copyOf(opts),
                        raDigits,
                        threshold,
                        Map.copyOf(promptVars));
            }
        }
    }
}
