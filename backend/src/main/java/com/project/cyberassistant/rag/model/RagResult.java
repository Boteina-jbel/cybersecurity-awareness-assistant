package com.project.cyberassistant.rag.model;

import java.util.List;

public record RagResult(
        String answer,
        List<CitationDto> citations,
        boolean grounded,
        RagStatus status,
        String modelUsed,
        List<RetrievedChunk> retrievedChunks
) {
}
