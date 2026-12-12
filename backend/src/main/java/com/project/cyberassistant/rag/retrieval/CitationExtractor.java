package com.project.cyberassistant.rag.retrieval;

import com.project.cyberassistant.rag.model.CitationDto;
import com.project.cyberassistant.rag.model.RetrievedChunk;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Extracts verified, deduplicated citations strictly from retrieved ChromaDB metadata.
 */
@Component
public class CitationExtractor {

    public List<CitationDto> extractVerifiedCitations(List<RetrievedChunk> retrievedChunks) {
        if (retrievedChunks == null || retrievedChunks.isEmpty()) {
            return List.of();
        }

        Map<String, CitationDto> deduplicated = new LinkedHashMap<>();
        for (RetrievedChunk chunk : retrievedChunks) {
            if (chunk.documentCode() == null || chunk.documentCode().isBlank()
                    || chunk.originalUrl() == null || chunk.originalUrl().isBlank()) {
                continue;
            }
            String key = chunk.documentCode() + "|" + (chunk.pageOrSection() != null ? chunk.pageOrSection() : "");
            double roundedScore = Math.round(chunk.similarityScore() * 1000.0) / 1000.0;
            CitationDto candidate = new CitationDto(
                    chunk.documentCode(),
                    chunk.title(),
                    chunk.organization(),
                    chunk.originalUrl(),
                    chunk.pageOrSection(),
                    roundedScore
            );
            deduplicated.merge(key, candidate, (existing, incoming) ->
                    incoming.relevanceScore() > existing.relevanceScore() ? incoming : existing
            );
        }

        List<CitationDto> citations = new ArrayList<>(deduplicated.values());
        citations.sort(Comparator.comparingDouble(CitationDto::relevanceScore).reversed());
        return citations;
    }
}
