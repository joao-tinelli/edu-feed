package br.edu.utfpr.edufeed.vlm.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PromptTemplateServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final PromptTemplateService service = new PromptTemplateService();

    @Test
    void rendersReadingPromptByteForByteEqualToGoldenFixture() throws IOException {
        LayoutSpec layoutSpec = new LayoutSpec.LayoutSpecConfig().layoutSpec(objectMapper);
        String rendered = service.renderResource("leitura_v2.template.txt", layoutSpec.readingPromptVariables());

        String expectedText = Files.readString(
                Path.of("src/test/resources/fixtures/prompt_leitura_v2_layout_1.2.rendered.txt"),
                StandardCharsets.UTF_8);
        JsonNode hashes = objectMapper.readTree(
                Files.readString(Path.of("src/test/resources/fixtures/hashes.json"), StandardCharsets.UTF_8));
        JsonNode readingHashes = hashes.get("prompt_leitura_v2_layout_1.2.rendered.txt");

        assertThat(rendered).isEqualTo(expectedText);
        assertThat(PromptTemplateService.sha256Hex(rendered)).isEqualTo(readingHashes.get("sha256").asText());
        assertThat(PromptTemplateService.sha256Hex16(rendered))
                .isEqualTo(readingHashes.get("hash_registrado_16").asText());
    }

    @Test
    void rendersJustificationDraftPromptWithEscapedJsonBraces() {
        String rendered = service.renderResource("justificativas_v1.txt", Map.of(
                "enunciado", "Qual estrutura usa LIFO?",
                "correta", "E",
                "alt_a", "Fila",
                "alt_b", "Árvore",
                "alt_c", "Grafo",
                "alt_d", "Hash",
                "alt_e", "Pilha"));

        assertThat(rendered)
                .contains("{\"justificativas\": {\"A\": \"...\"")
                .contains("Alternativa correta: E")
                .contains("E) Pilha");
        assertThat(PromptTemplateService.sha256Hex16(rendered)).hasSize(16);
    }

    @Test
    void rejectsMissingVariableOrMalformedBraces() {
        assertThatThrownBy(() -> PromptTemplateService.renderTemplate("Olá {ausente}", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ausente");

        assertThatThrownBy(() -> PromptTemplateService.renderTemplate("Chave {aberta", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> PromptTemplateService.renderTemplate("Chave } solta", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
