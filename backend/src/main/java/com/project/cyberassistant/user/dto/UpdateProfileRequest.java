package com.project.cyberassistant.user.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
        String fullName,

        @Pattern(regexp = "^(en|fr)$", message = "Preferred language must be 'en' or 'fr'")
        String preferredLanguage
) {
}
