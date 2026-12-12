package com.project.cyberassistant.config;

import com.project.cyberassistant.user.entity.Role;
import com.project.cyberassistant.user.entity.User;
import com.project.cyberassistant.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrapSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapSeeder.class);

    private final AdminSeedProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapSeeder(
            AdminSeedProperties properties,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.enabled() || properties.email() == null || properties.email().isBlank()) {
            return;
        }
        String normalizedEmail = properties.email().trim().toLowerCase();
        if (!userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            User admin = new User(
                    properties.fullName() != null ? properties.fullName() : "System Administrator",
                    normalizedEmail,
                    passwordEncoder.encode(properties.password()),
                    Role.ROLE_ADMIN,
                    "en"
            );
            userRepository.save(admin);
            log.info("Seeded initial administrator account: {}", normalizedEmail);
        }
    }
}
