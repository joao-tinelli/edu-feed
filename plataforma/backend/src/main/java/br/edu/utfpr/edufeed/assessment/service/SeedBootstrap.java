package br.edu.utfpr.edufeed.assessment.service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Executa a carga da turma e da avaliação fictícia quando o perfil {@code seed} está ativo (CA-12.5).
 */
@Component
@Profile("seed")
@Order(20)
public class SeedBootstrap implements ApplicationRunner {

    private final AssessmentSeedService seedService;

    public SeedBootstrap(AssessmentSeedService seedService) {
        this.seedService = seedService;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedService.seedDefaultClassroomAndAssessment();
    }
}
