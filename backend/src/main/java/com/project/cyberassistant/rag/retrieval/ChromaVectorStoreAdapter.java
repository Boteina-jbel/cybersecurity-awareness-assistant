package com.project.cyberassistant.rag.retrieval;

import com.project.cyberassistant.common.exception.ExternalServiceException;
import com.project.cyberassistant.rag.model.RetrievalFilter;
import com.project.cyberassistant.rag.model.RetrievedChunk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chroma.vectorstore.ChromaApi;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class ChromaVectorStoreAdapter implements VectorStoreAdapter {

    private static final Logger log = LoggerFactory.getLogger(ChromaVectorStoreAdapter.class);
    private static final int UPSERT_BATCH_SIZE = 20;
    private static final long INTER_BATCH_DELAY_MS = 500L;
    private static final int MAX_UPSERT_RETRIES = 6;
    private static final long INITIAL_RETRY_BACKOFF_MS = 2_000L;
    private static final long MAX_RETRY_BACKOFF_MS = 60_000L;

    private final ObjectProvider<VectorStore> vectorStoreProvider;
    private final ObjectProvider<ChromaApi> chromaApiProvider;
    private final String tenantName;
    private final String databaseName;
    private final String collectionName;

    public ChromaVectorStoreAdapter(
            ObjectProvider<VectorStore> vectorStoreProvider,
            ObjectProvider<ChromaApi> chromaApiProvider,
            @Value("${spring.ai.vectorstore.chroma.tenant-name:default_tenant}") String tenantName,
            @Value("${spring.ai.vectorstore.chroma.database-name:default_database}") String databaseName,
            @Value("${spring.ai.vectorstore.chroma.collection-name:cybersecurity_knowledge}") String collectionName
    ) {
        this.vectorStoreProvider = vectorStoreProvider;
        this.chromaApiProvider = chromaApiProvider;
        this.tenantName = tenantName;
        this.databaseName = databaseName;
        this.collectionName = collectionName;
    }

    @Override
    public void upsertChunks(List<Document> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            return;
        }
        VectorStore store = requireVectorStore();
        try {
            for (int i = 0; i < chunks.size(); i += UPSERT_BATCH_SIZE) {
                int end = Math.min(chunks.size(), i + UPSERT_BATCH_SIZE);
                List<Document> batch = chunks.subList(i, end);
                upsertBatchWithRetry(store, batch, i, chunks.size());
                if (end < chunks.size()) {
                    sleepQuietly(INTER_BATCH_DELAY_MS);
                }
            }
        } catch (ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to upsert {} chunks into ChromaDB: {}", chunks.size(), ex.getMessage(), ex);
            throw new ExternalServiceException("Failed to store document vectors in ChromaDB: " + ex.getMessage(), ex);
        }
    }

    private void upsertBatchWithRetry(VectorStore store, List<Document> batch, int offset, int totalChunks) {
        long backoffMs = INITIAL_RETRY_BACKOFF_MS;
        Exception lastException = null;

        for (int attempt = 1; attempt <= MAX_UPSERT_RETRIES; attempt++) {
            try {
                store.add(batch);
                return;
            } catch (Exception ex) {
                lastException = ex;
                if (attempt == MAX_UPSERT_RETRIES) {
                    break;
                }
                log.warn("ChromaDB/embedding upsert failed for batch [{}-{} of {}] (attempt {}/{}): {}. Retrying in {} ms...",
                        offset, offset + batch.size(), totalChunks, attempt, MAX_UPSERT_RETRIES, ex.getMessage(), backoffMs);
                sleepQuietly(backoffMs);
                backoffMs = Math.min(MAX_RETRY_BACKOFF_MS, backoffMs * 2);
            }
        }

        String detail = lastException != null && lastException.getMessage() != null
                ? lastException.getMessage()
                : "unknown error";
        log.error("Exhausted {} retries upserting batch [{}-{} of {}] into ChromaDB: {}",
                MAX_UPSERT_RETRIES, offset, offset + batch.size(), totalChunks, detail, lastException);
        throw new ExternalServiceException("Failed to store document vectors in ChromaDB: " + detail, lastException);
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new ExternalServiceException("Vector ingestion interrupted", ie);
        }
    }

    @Override
    public List<RetrievedChunk> similaritySearch(
            String query,
            int topK,
            double similarityThreshold,
            RetrievalFilter filter
    ) {
        VectorStore store = requireVectorStore();
        try {
            SearchRequest.Builder builder = SearchRequest.builder()
                    .query(query)
                    .topK(topK)
                    .similarityThreshold(similarityThreshold);

            Filter.Expression expr = buildFilterExpression(filter);
            if (expr != null) {
                builder.filterExpression(expr);
            }

            List<Document> matches = store.similaritySearch(builder.build());
            if (matches == null || matches.isEmpty()) {
                return List.of();
            }

            List<RetrievedChunk> results = new ArrayList<>(matches.size());
            for (Document doc : matches) {
                results.add(toRetrievedChunk(doc));
            }
            return results;
        } catch (Exception ex) {
            log.error("ChromaDB similarity search failed: {}", ex.getMessage(), ex);
            throw new ExternalServiceException("Vector similarity search in ChromaDB is currently unavailable", ex);
        }
    }

    @Override
    public void deleteByDocumentCode(String documentCode) {
        if (documentCode == null || documentCode.isBlank()) {
            return;
        }
        VectorStore store = requireVectorStore();
        try {
            FilterExpressionBuilder b = new FilterExpressionBuilder();
            store.delete(b.eq("documentCode", documentCode).build());
        } catch (Exception ex) {
            log.warn("Could not delete vectors for documentCode={} from ChromaDB: {}", documentCode, ex.getMessage());
            throw new ExternalServiceException("Failed to delete vectors for document " + documentCode + " from ChromaDB", ex);
        }
    }

    @Override
    public void clearCollection() {
        ChromaApi api = chromaApiProvider.getIfAvailable();
        if (api == null) {
            log.warn("ChromaApi bean unavailable; cannot drop collection {}", collectionName);
            return;
        }
        try {
            ChromaApi.Collection existing = api.getCollection(tenantName, databaseName, collectionName);
            if (existing != null) {
                api.deleteCollection(tenantName, databaseName, collectionName);
                api.createCollection(tenantName, databaseName, new ChromaApi.CreateCollectionRequest(collectionName));
                log.info("Cleared and recreated ChromaDB collection '{}'", collectionName);
            }
        } catch (Exception ex) {
            log.error("Failed to clear ChromaDB collection '{}': {}", collectionName, ex.getMessage(), ex);
            throw new ExternalServiceException("Failed to reset ChromaDB collection during reindex", ex);
        }
    }

    private VectorStore requireVectorStore() {
        VectorStore store = vectorStoreProvider.getIfAvailable();
        if (store == null) {
            throw new ExternalServiceException("ChromaDB VectorStore bean is not configured in this runtime profile", null);
        }
        return store;
    }

    private Filter.Expression buildFilterExpression(RetrievalFilter filter) {
        if (filter == null) {
            return null;
        }
        FilterExpressionBuilder b = new FilterExpressionBuilder();
        FilterExpressionBuilder.Op op = null;

        if (filter.category() != null) {
            op = b.eq("category", filter.category().name());
        }
        if (filter.language() != null && !filter.language().isBlank()) {
            FilterExpressionBuilder.Op langOp = b.eq("language", filter.language().trim().toLowerCase());
            op = (op == null) ? langOp : b.and(op, langOp);
        }
        return op != null ? op.build() : null;
    }

    private RetrievedChunk toRetrievedChunk(Document doc) {
        Map<String, Object> m = doc.getMetadata();
        double score = doc.getScore() != null ? doc.getScore() : 0.0;
        // Clamp score cleanly to [0.0, 1.0]
        score = Math.max(0.0, Math.min(1.0, score));
        return new RetrievedChunk(
                doc.getId(),
                doc.getText() != null ? doc.getText() : "",
                str(m, "documentCode"),
                str(m, "title"),
                str(m, "organization"),
                str(m, "originalUrl"),
                str(m, "category"),
                str(m, "language"),
                str(m, "publicationDate"),
                str(m, "pageOrSection"),
                score
        );
    }

    private String str(Map<String, Object> map, String key) {
        Object val = map != null ? map.get(key) : null;
        return val != null ? val.toString() : "";
    }
}
