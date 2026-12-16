package br.edu.utfpr.edufeed.vlm.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/**
 * Carrega templates de {@code classpath:prompts/} e os renderiza com a sintaxe {@code str.format}
 * do Python ({@code {chave}} e escapes {@code {{} / {@code }}}), produzindo saída idêntica ao experimento.
 */
@Service
public class PromptTemplateService {

    private final ConcurrentHashMap<String, String> templateCache = new ConcurrentHashMap<>();

    public String loadTemplate(String resourceName) {
        return templateCache.computeIfAbsent(resourceName, name -> {
            ClassPathResource res = new ClassPathResource("prompts/" + name);
            try (InputStream in = res.getInputStream()) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new IllegalStateException("Não foi possível carregar o template prompts/" + name, ex);
            }
        });
    }

    public String renderResource(String resourceName, Map<String, String> variables) {
        return renderTemplate(loadTemplate(resourceName), variables);
    }

    public static String renderTemplate(String template, Map<String, String> variables) {
        StringBuilder out = new StringBuilder(template.length() + 256);
        int len = template.length();
        int i = 0;
        while (i < len) {
            char ch = template.charAt(i);
            if (ch == '{') {
                if (i + 1 < len && template.charAt(i + 1) == '{') {
                    out.append('{');
                    i += 2;
                    continue;
                }
                int close = template.indexOf('}', i + 1);
                if (close < 0) {
                    throw new IllegalArgumentException("Chave '{' não fechada no template.");
                }
                String key = template.substring(i + 1, close);
                String value = variables.get(key);
                if (value == null) {
                    throw new IllegalArgumentException("Variável ausente na renderização do prompt: " + key);
                }
                out.append(value);
                i = close + 1;
            } else if (ch == '}') {
                if (i + 1 < len && template.charAt(i + 1) == '}') {
                    out.append('}');
                    i += 2;
                    continue;
                }
                throw new IllegalArgumentException("Chave '}' solta no template.");
            } else {
                out.append(ch);
                i++;
            }
        }
        return out.toString();
    }

    public static String sha256Hex(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public static String sha256Hex16(String text) {
        return sha256Hex(text).substring(0, 16);
    }
}
