package com.project.cyberassistant.user.dto;

import com.project.cyberassistant.user.entity.Role;
import com.project.cyberassistant.user.entity.User;

import java.time.Instant;
import java.util.UUID;

public record UserProfileDto(
        UUID id,
        String fullName,
        String email,
        Role role,
        String preferredLanguage,
        Instant createdAt
) {
    public static UserProfileDto from(User user) {
        return new UserProfileDto(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getPreferredLanguage(),
                user.getCreatedAt()
        );
    }
}
