package com.project.cyberassistant.rag.model;

public record RetrievedChunk(
        String chunkId,
        String text,
        String documentCode,
        String title,
        String organization,
        String originalUrl,
        String category,
        String language,
        String publicationDate,
        String pageOrSection,
        double similarityScore
) {
}
