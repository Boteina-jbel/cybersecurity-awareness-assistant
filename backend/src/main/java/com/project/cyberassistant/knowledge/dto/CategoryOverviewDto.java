package com.project.cyberassistant.knowledge.dto;

import com.project.cyberassistant.document.entity.DocumentCategory;

import java.util.List;

public record CategoryOverviewDto(
        DocumentCategory category,
        String slug,
        String title,
        String description,
        String icon,
        String accentColor,
        long indexedDocumentCount,
        List<String> starterPrompts
) {
}
