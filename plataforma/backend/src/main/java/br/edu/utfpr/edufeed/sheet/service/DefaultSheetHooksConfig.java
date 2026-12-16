package br.edu.utfpr.edufeed.sheet.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DefaultSheetHooksConfig {

    @Bean
    @ConditionalOnMissingBean(SheetPostReadingHook.class)
    public SheetPostReadingHook noopSheetPostReadingHook() {
        return (sheet, reading) -> {
            // Nota, sinais (Spec 14) e feedback (Spec 15) conectam-se aqui
        };
    }
}
