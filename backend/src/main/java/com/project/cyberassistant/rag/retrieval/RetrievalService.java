package com.project.cyberassistant.rag.retrieval;

import com.project.cyberassistant.config.RagProperties;
import com.project.cyberassistant.document.entity.DocumentCategory;
import com.project.cyberassistant.rag.model.RetrievalFilter;
import com.project.cyberassistant.rag.model.RetrievedChunk;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class RetrievalService {

    private final VectorStoreAdapter vectorStoreAdapter;
    private final RagProperties ragProperties;

    public RetrievalService(VectorStoreAdapter vectorStoreAdapter, RagProperties ragProperties) {
        this.vectorStoreAdapter = vectorStoreAdapter;
        this.ragProperties = ragProperties;
    }

    public List<RetrievedChunk> retrieveRelevantChunks(String standaloneQuery, DocumentCategory categoryFilter) {
        // Leave language unfiltered by default to allow cross-lingual EN <-> FR retrieval via multilingual embeddings
        RetrievalFilter filter = new RetrievalFilter(categoryFilter, null);
        List<RetrievedChunk> rawMatches = vectorStoreAdapter.similaritySearch(
                standaloneQuery,
                ragProperties.topK(),
                ragProperties.similarityThreshold(),
                filter
        );

        return rawMatches.stream()
                .filter(chunk -> chunk.similarityScore() >= ragProperties.similarityThreshold())
                .filter(chunk -> chunk.text() != null && !chunk.text().isBlank())
                .sorted(Comparator.comparingDouble(RetrievedChunk::similarityScore).reversed())
                .limit(ragProperties.topK())
                .toList();
    }
}
