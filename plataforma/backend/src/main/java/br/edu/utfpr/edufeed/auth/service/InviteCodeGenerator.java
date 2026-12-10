package br.edu.utfpr.edufeed.auth.service;

import java.security.SecureRandom;
import java.util.function.Predicate;

import org.springframework.stereotype.Component;

/**
 * Gera códigos de convite de 12 caracteres sem caracteres ambíguos ({@code 0, O, 1, I, L}).
 */
@Component
public class InviteCodeGenerator {

    public static final String ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    public static final int CODE_LENGTH = 12;
    private static final int MAX_ATTEMPTS = 10;

    private final SecureRandom secureRandom = new SecureRandom();

    public String generateCode() {
        char[] buf = new char[CODE_LENGTH];
        for (int i = 0; i < CODE_LENGTH; i++) {
            buf[i] = ALPHABET.charAt(secureRandom.nextInt(ALPHABET.length()));
        }
        return new String(buf);
    }

    public String generateUniqueCode(Predicate<String> existsChecker) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            String candidate = generateCode();
            if (!existsChecker.test(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Não foi possível gerar um código de convite único.");
    }
}
