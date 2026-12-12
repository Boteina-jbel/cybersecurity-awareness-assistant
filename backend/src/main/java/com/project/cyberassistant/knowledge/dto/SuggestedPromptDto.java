package com.project.cyberassistant.knowledge.dto;

import com.project.cyberassistant.document.entity.DocumentCategory;

public record SuggestedPromptDto(
        String text,
        DocumentCategory category
) {
}
