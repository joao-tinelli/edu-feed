package br.edu.utfpr.edufeed.vlm.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

@Service
public class VlmJsonValidator {

    private static final Pattern CODE_FENCE = Pattern.compile("```(?:json)?\\s*([\\s\\S]*?)\\s*```", Pattern.CASE_INSENSITIVE);

    private final ObjectMapper objectMapper;
    private final JsonSchemaFactory schemaFactory;
    private final ConcurrentHashMap<String, JsonSchema> schemaCache = new ConcurrentHashMap<>();

    public VlmJsonValidator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.schemaFactory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7);
    }

    public static Optional<String> extractJsonCandidate(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return Optional.empty();
        }
        Matcher matcher = CODE_FENCE.matcher(rawText);
        if (matcher.find()) {
            return Optional.of(matcher.group(1).trim());
        }
        int firstBrace = rawText.indexOf('{');
        int lastBrace = rawText.lastIndexOf('}');
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return Optional.of(rawText.substring(firstBrace, lastBrace + 1).trim());
        }
        return Optional.empty();
    }

    public Optional<JsonNode> extractAndValidate(String rawText, String schemaResourceName) {
        Optional<String> candidate = extractJsonCandidate(rawText);
        if (candidate.isEmpty()) {
            return Optional.empty();
        }
        try {
            JsonNode node = objectMapper.readTree(candidate.get());
            if (!validateNode(node, schemaResourceName)) {
                return Optional.empty();
            }
            return Optional.of(node);
        } catch (IOException ex) {
            return Optional.empty();
        }
    }

    public boolean validateNode(JsonNode node, String schemaResourceName) {
        if (node == null) {
            return false;
        }
        JsonSchema schema = loadSchema(schemaResourceName);
        Set<ValidationMessage> errors = schema.validate(node);
        return errors.isEmpty();
    }

    private JsonSchema loadSchema(String schemaResourceName) {
        return schemaCache.computeIfAbsent(schemaResourceName, name -> {
            ClassPathResource resource = new ClassPathResource("schemas/" + name);
            try (InputStream in = resource.getInputStream()) {
                return schemaFactory.getSchema(in);
            } catch (IOException ex) {
                throw new IllegalStateException("Não foi possível carregar schemas/" + name, ex);
            }
        });
    }
}
