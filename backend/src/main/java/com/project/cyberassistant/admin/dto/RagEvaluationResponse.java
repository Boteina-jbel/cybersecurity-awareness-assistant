package com.project.cyberassistant.admin.dto;

import com.project.cyberassistant.rag.model.CitationDto;
import com.project.cyberassistant.rag.model.RagResult;
import com.project.cyberassistant.rag.model.RagStatus;
import com.project.cyberassistant.rag.model.RetrievedChunk;

import java.time.Instant;
import java.util.List;

/**
 * Evaluation-only response exposing the real RAG output alongside the exact
 * retrieved ChromaDB chunk texts and metadata required by RAGAS.
 */
public record RagEvaluationResponse(
        String question,
        String answer,
        boolean grounded,
        RagStatus status,
        String modelUsed,
        List<String> retrievedContexts,
        List<RetrievedChunk> retrievedChunks,
        List<CitationDto> citations,
        long latencyMs,
        Instant evaluatedAt
) {
    public static RagEvaluationResponse from(String question, RagResult result, long latencyMs) {
        List<RetrievedChunk> chunks = result.retrievedChunks() != null ? result.retrievedChunks() : List.of();
        List<String> contexts = chunks.stream()
                .map(RetrievedChunk::text)
                .toList();
        List<CitationDto> citations = result.citations() != null ? result.citations() : List.of();

        return new RagEvaluationResponse(
                question,
                result.answer(),
                result.grounded(),
                result.status(),
                result.modelUsed(),
                contexts,
                chunks,
                citations,
                latencyMs,
                Instant.now()
        );
    }
}
