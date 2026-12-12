package com.project.cyberassistant.rag.retrieval;

import com.project.cyberassistant.rag.model.RetrievalFilter;
import com.project.cyberassistant.rag.model.RetrievedChunk;
import org.springframework.ai.document.Document;

import java.util.List;

/**
 * Domain abstraction decoupling RAG and Document Ingestion from ChromaDB specifics (DIP).
 */
public interface VectorStoreAdapter {

    void upsertChunks(List<Document> chunks);

    List<RetrievedChunk> similaritySearch(
            String query,
            int topK,
            double similarityThreshold,
            RetrievalFilter filter
    );

    void deleteByDocumentCode(String documentCode);

    void clearCollection();
}
