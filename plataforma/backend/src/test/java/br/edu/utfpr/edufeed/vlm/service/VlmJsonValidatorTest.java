package br.edu.utfpr.edufeed.vlm.service;

import java.util.Optional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VlmJsonValidatorTest {

    private final VlmJsonValidator validator = new VlmJsonValidator(new ObjectMapper());

    @Test
    void extractsAndValidatesJustificationJsonWithOrWithoutCodeFence() {
        String rawFenced = """
                Aqui está o resultado:
                ```json
                {
                  "justificativas": {
                    "A": "A alternativa está correta porque define o caso base.",
                    "B": "A alternativa está errada porque confunde fila com pilha.",
                    "C": "A alternativa está errada porque ignora o pior caso.",
                    "D": "A alternativa está errada porque descreve ordenação.",
                    "E": "A alternativa está errada porque exige grafo ponderado."
                  }
                }
                ```
                """;

        Optional<JsonNode> parsed = validator.extractAndValidate(rawFenced, "esquema_justificativas.json");
        assertThat(parsed).isPresent();
        assertThat(parsed.get().path("justificativas").path("A").asText())
                .startsWith("A alternativa está correta porque");
    }

    @Test
    void rejectsMissingOptionEmptyStringExtraFieldOrNonJson() {
        String missingE = """
                {"justificativas": {"A": "x", "B": "x", "C": "x", "D": "x"}}
                """;
        String emptyA = """
                {"justificativas": {"A": "", "B": "x", "C": "x", "D": "x", "E": "x"}}
                """;
        String extraF = """
                {"justificativas": {"A": "x", "B": "x", "C": "x", "D": "x", "E": "x", "F": "x"}}
                """;

        assertThat(validator.extractAndValidate(missingE, "esquema_justificativas.json")).isEmpty();
        assertThat(validator.extractAndValidate(emptyA, "esquema_justificativas.json")).isEmpty();
        assertThat(validator.extractAndValidate(extraF, "esquema_justificativas.json")).isEmpty();
        assertThat(validator.extractAndValidate("texto sem chaves json", "esquema_justificativas.json")).isEmpty();
        assertThat(validator.extractAndValidate("{json quebrado", "esquema_justificativas.json")).isEmpty();
        assertThat(validator.extractAndValidate("   ", "esquema_justificativas.json")).isEmpty();
    }
}
