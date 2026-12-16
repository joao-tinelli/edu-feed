package br.edu.utfpr.edufeed.common;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Garante que todas as cópias de templates, esquemas e fixtures em {@code backend/src/}
 * permanecem idênticas, byte a byte, à fonte de verdade em {@code plataforma/specs/fixtures/}.
 */
class FixturesSyncTest {

    private static final Path SPECS_FIXTURES = Path.of("..", "specs", "fixtures").normalize();
    private static final Path MAIN_RESOURCES = Path.of("src", "main", "resources");
    private static final Path TEST_FIXTURES = Path.of("src", "test", "resources", "fixtures");

    private static final Map<String, Path> MAIN_RESOURCE_COPIES = Map.of(
            "leitura_v2.template.txt", MAIN_RESOURCES.resolve("prompts/leitura_v2.template.txt"),
            "feedback_v1.template.txt", MAIN_RESOURCES.resolve("prompts/feedback_v1.template.txt"),
            "esquema_leitura.json", MAIN_RESOURCES.resolve("schemas/esquema_leitura.json"),
            "esquema_feedback.json", MAIN_RESOURCES.resolve("schemas/esquema_feedback.json"),
            "layout_1.2.json", MAIN_RESOURCES.resolve("fixtures/layout_1.2.json"),
            "folha_respostas_layout_1.2.pdf", MAIN_RESOURCES.resolve("fixtures/folha_respostas_layout_1.2.pdf"),
            "avaliacao_ficticia_v1.json", MAIN_RESOURCES.resolve("fixtures/avaliacao_ficticia_v1.json"),
            "imagens/gabarito_real.json", MAIN_RESOURCES.resolve("fixtures/imagens/gabarito_real.json"));

    @Test
    void mainResourcesPromptsAndSchemasAreIdenticalToSpecsFixtures() throws IOException {
        assertThat(SPECS_FIXTURES).isDirectory();
        for (Map.Entry<String, Path> entry : MAIN_RESOURCE_COPIES.entrySet()) {
            Path original = SPECS_FIXTURES.resolve(entry.getKey());
            Path copy = entry.getValue();
            assertThat(original).as("fixture original %s", original).isRegularFile();
            assertThat(copy).as("cópia em resources %s", copy).isRegularFile();
            assertThat(Files.readAllBytes(copy))
                    .as("conteúdo byte a byte de %s deve ser idêntico a %s", copy, original)
                    .isEqualTo(Files.readAllBytes(original));
        }
    }

    @Test
    void testResourcesFixturesAreIdenticalToSpecsFixtures() throws IOException {
        assertThat(SPECS_FIXTURES).isDirectory();
        assertThat(TEST_FIXTURES).isDirectory();

        List<Path> originals;
        try (Stream<Path> walk = Files.walk(SPECS_FIXTURES)) {
            originals = walk.filter(Files::isRegularFile).sorted().toList();
        }
        assertThat(originals).isNotEmpty();

        for (Path original : originals) {
            Path relative = SPECS_FIXTURES.relativize(original);
            Path copy = TEST_FIXTURES.resolve(relative);
            assertThat(copy).as("cópia de teste %s", copy).isRegularFile();
            assertThat(Files.readAllBytes(copy))
                    .as("conteúdo byte a byte de %s deve ser idêntico a %s", copy, original)
                    .isEqualTo(Files.readAllBytes(original));
        }
    }

    @Test
    void renderedPromptsMatchExpectedSha256Hashes() throws IOException, NoSuchAlgorithmException {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode hashes = mapper.readTree(Files.readAllBytes(TEST_FIXTURES.resolve("hashes.json")));

        var fields = hashes.fields();
        while (fields.hasNext()) {
            var entry = fields.next();
            String fileName = entry.getKey();
            String expectedSha256 = entry.getValue().get("sha256").asText();
            byte[] content = Files.readAllBytes(TEST_FIXTURES.resolve(fileName));
            String actualSha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
            assertThat(actualSha256)
                    .as("SHA-256 de %s", fileName)
                    .isEqualTo(expectedSha256);
        }
    }
}
