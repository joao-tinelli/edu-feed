package br.edu.utfpr.edufeed.auth.service;

import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InviteCodeGeneratorTest {

    @Test
    void generatedCodesHave12CharsAndNeverContainAmbiguousCharacters() {
        InviteCodeGenerator generator = new InviteCodeGenerator();
        Set<Character> forbidden = Set.of('0', 'O', '1', 'I', 'L');

        for (int i = 0; i < 250; i++) {
            String code = generator.generateCode();
            assertThat(code).hasSize(12).matches("^[2-9A-HJ-KM-NP-Z]{12}$");
            for (char c : code.toCharArray()) {
                assertThat(forbidden).doesNotContain(c);
            }
        }
    }

    @Test
    void generateUniqueCodeRetriesOnCollisionAndFailsWhenExhausted() {
        InviteCodeGenerator generator = new InviteCodeGenerator();
        AtomicInteger calls = new AtomicInteger();

        String code = generator.generateUniqueCode(c -> calls.incrementAndGet() < 3);
        assertThat(code).hasSize(12);
        assertThat(calls.get()).isEqualTo(3);

        assertThatThrownBy(() -> generator.generateUniqueCode(c -> true))
                .isInstanceOf(IllegalStateException.class);
    }
}
