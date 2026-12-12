package com.project.cyberassistant.admin.dto;

import com.project.cyberassistant.user.entity.Role;
import com.project.cyberassistant.user.entity.User;

import java.time.Instant;
import java.util.UUID;

public record AdminUserDto(
        UUID id,
        String fullName,
        String email,
        Role role,
        String preferredLanguage,
        boolean enabled,
        Instant createdAt
) {
    public static AdminUserDto from(User user) {
        return new AdminUserDto(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getPreferredLanguage(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }
}
