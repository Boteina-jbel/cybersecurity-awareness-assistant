package com.project.cyberassistant.admin.dto;

import com.project.cyberassistant.document.entity.DocumentCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RagEvaluationRequest(
        @NotBlank(message = "Question must not be blank")
        @Size(min = 3, max = 2000, message = "Question must be between 3 and 2000 characters")
        String question,

        DocumentCategory category,

        @Pattern(regexp = "^(en|fr)$", message = "Language must be 'en' or 'fr'")
        String language
) {
}
