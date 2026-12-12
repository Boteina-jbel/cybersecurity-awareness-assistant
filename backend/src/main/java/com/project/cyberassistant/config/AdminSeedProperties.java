package com.project.cyberassistant.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.admin-seed")
public record AdminSeedProperties(
        boolean enabled,
        String email,
        String password,
        String fullName
) {
}
