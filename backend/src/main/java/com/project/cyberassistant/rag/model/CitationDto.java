package com.project.cyberassistant.rag.model;

public record CitationDto(
        String documentCode,
        String title,
        String organization,
        String originalUrl,
        String pageOrSection,
        double relevanceScore
) {
}
