package com.ecommerce.user.config;

import com.ecommerce.user.entity.Role;
import com.ecommerce.user.entity.User;
import com.ecommerce.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean seedEnabled;
    private final String adminName;
    private final String adminEmail;
    private final String adminPassword;

    public AdminInitializer(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        @Value("${app.admin.seed.enabled:false}") boolean seedEnabled,
        @Value("${app.admin.name:System Admin}") String adminName,
        @Value("${app.admin.email:}") String adminEmail,
        @Value("${app.admin.password:}") String adminPassword
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedEnabled = seedEnabled;
        this.adminName = adminName;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        if (!seedEnabled) return;
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            log.warn("APP_ADMIN_SEED_ENABLED is true but email/password is missing; skipping.");
            return;
        }
        String email = adminEmail.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.info("Admin account {} already exists; skipping.", email);
            return;
        }
        userRepository.save(new User(adminName.trim(), email, passwordEncoder.encode(adminPassword), Role.ROLE_ADMIN));
        log.info("Bootstrapped initial ROLE_ADMIN account for {}", email);
    }
}
