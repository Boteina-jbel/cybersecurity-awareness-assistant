package com.project.cyberassistant.chat.dto;

import com.project.cyberassistant.document.entity.DocumentCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ChatRequest(
        @NotBlank(message = "Question must not be blank")
        @Size(min = 3, max = 2000, message = "Question must be between 3 and 2000 characters")
        String question,

        UUID conversationId,

        DocumentCategory category,

        @Pattern(regexp = "^(en|fr)$", message = "Language must be 'en' or 'fr'")
        String language
) {
}
