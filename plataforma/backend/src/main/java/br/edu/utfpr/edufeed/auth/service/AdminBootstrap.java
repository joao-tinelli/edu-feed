package br.edu.utfpr.edufeed.auth.service;

import java.time.Clock;

import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.domain.Role;
import br.edu.utfpr.edufeed.auth.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Garante a existência do administrador inicial na subida da aplicação (CA-10.1).
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String adminEmail;
    private final String adminPassword;

    public AdminBootstrap(
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            Clock clock,
            @Value("${edufeed.admin.email}") String adminEmail,
            @Value("${edufeed.admin.password}") String adminPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensureInitialAdmin();
    }

    @Transactional
    public void ensureInitialAdmin() {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            throw new IllegalStateException("ADMIN_EMAIL e ADMIN_PASSWORD são obrigatórios para criar o administrador inicial.");
        }
        AppUser admin = new AppUser(
                adminEmail,
                passwordEncoder.encode(adminPassword),
                "Administrador",
                Role.ADMIN,
                clock.instant());
        AppUser saved = userRepository.save(admin);
        log.info("Administrador inicial criado (id={})", saved.getId());
    }
}
