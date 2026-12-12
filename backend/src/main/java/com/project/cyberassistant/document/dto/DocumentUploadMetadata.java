package com.project.cyberassistant.document.dto;

import com.project.cyberassistant.document.entity.DocumentCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DocumentUploadMetadata(
        @NotBlank @Size(max = 300) String title,
        @NotBlank @Size(max = 160) String organization,
        @NotNull DocumentCategory category,
        @NotBlank @Pattern(regexp = "^(en|fr)$", message = "Language must be 'en' or 'fr'") String language,
        @NotBlank @Size(max = 1000) String originalUrl,
        @Size(max = 32) String publicationDate,
        @Size(max = 200) String license
) {
}
