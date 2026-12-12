package com.project.cyberassistant.document.ingestion;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.cyberassistant.config.IngestionProperties;
import com.project.cyberassistant.config.RagProperties;
import com.project.cyberassistant.document.dto.SourcesManifestDto;
import com.project.cyberassistant.document.entity.DocumentCategory;
import com.project.cyberassistant.document.entity.DocumentFormat;
import com.project.cyberassistant.document.entity.IngestionJob;
import com.project.cyberassistant.document.entity.IngestionStatus;
import com.project.cyberassistant.document.entity.JobStatus;
import com.project.cyberassistant.document.entity.KnowledgeDocument;
import com.project.cyberassistant.document.loader.DocumentLoader;
import com.project.cyberassistant.document.loader.DocumentLoaderRegistry;
import com.project.cyberassistant.document.loader.ExtractedSegment;
import com.project.cyberassistant.document.processor.ConfigurableDocumentChunker;
import com.project.cyberassistant.document.processor.Sha256ChecksumService;
import com.project.cyberassistant.document.repository.IngestionJobRepository;
import com.project.cyberassistant.document.repository.KnowledgeDocumentRepository;
import com.project.cyberassistant.rag.retrieval.VectorStoreAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Dedicated async worker bean executing idempotent corpus ingestion and vectorization.
 */
@Component
public class DocumentIngestionWorker {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestionWorker.class);

    private final ObjectMapper objectMapper;
    private final IngestionProperties ingestionProperties;
    private final RagProperties ragProperties;
    private final KnowledgeDocumentRepository documentRepository;
    private final IngestionJobRepository jobRepository;
    private final DocumentLoaderRegistry loaderRegistry;
    private final ConfigurableDocumentChunker chunker;
    private final Sha256ChecksumService checksumService;
    private final VectorStoreAdapter vectorStoreAdapter;

    public DocumentIngestionWorker(
            ObjectMapper objectMapper,
            IngestionProperties ingestionProperties,
            RagProperties ragProperties,
            KnowledgeDocumentRepository documentRepository,
            IngestionJobRepository jobRepository,
            DocumentLoaderRegistry loaderRegistry,
            ConfigurableDocumentChunker chunker,
            Sha256ChecksumService checksumService,
            VectorStoreAdapter vectorStoreAdapter
    ) {
        this.objectMapper = objectMapper;
        this.ingestionProperties = ingestionProperties;
        this.ragProperties = ragProperties;
        this.documentRepository = documentRepository;
        this.jobRepository = jobRepository;
        this.loaderRegistry = loaderRegistry;
        this.chunker = chunker;
        this.checksumService = checksumService;
        this.vectorStoreAdapter = vectorStoreAdapter;
    }

    @Async("ingestionTaskExecutor")
    public void executeManifestIngestion(UUID jobId, boolean forceReindex) {
        IngestionJob job = jobRepository.findById(jobId).orElse(null);
        if (job == null) {
            return;
        }
        job.setStatus(JobStatus.RUNNING);
        jobRepository.save(job);

        try {
            Path corpusRoot = Path.of(ingestionProperties.corpusDirectory()).toAbsolutePath().normalize();
            Path manifestPath = corpusRoot.resolve(ingestionProperties.manifestFilename());
            if (!Files.exists(manifestPath)) {
                throw new IOException("Manifest not found at " + manifestPath);
            }

            if (forceReindex) {
                log.info("Force reindex requested: clearing ChromaDB collection before re-embedding corpus");
                vectorStoreAdapter.clearCollection();
            }

            SourcesManifestDto manifest = objectMapper.readValue(manifestPath.toFile(), SourcesManifestDto.class);
            List<SourcesManifestDto.ManifestSourceItem> items = manifest.sources() != null ? manifest.sources() : List.of();
            job.setTotalFiles(items.size());
            jobRepository.save(job);

            int processed = 0;
            int skipped = 0;
            int failed = 0;

            for (SourcesManifestDto.ManifestSourceItem item : items) {
                try {
                    Path filePath = corpusRoot.resolve(item.localPath()).normalize();
                    if (!filePath.startsWith(corpusRoot) || !Files.exists(filePath)) {
                        throw new IOException("Corpus file missing or invalid path: " + item.localPath());
                    }

                    String actualSha256 = checksumService.computeFileSha256(filePath);
                    long actualSize = Files.size(filePath);
                    KnowledgeDocument existing = documentRepository.findByDocumentCode(item.documentId()).orElse(null);

                    boolean unchanged = !forceReindex
                            && existing != null
                            && existing.getStatus() == IngestionStatus.INDEXED
                            && actualSha256.equalsIgnoreCase(existing.getSha256Hash())
                            && ragProperties.embeddingModelName().equals(existing.getEmbeddingModel())
                            && Integer.valueOf(ragProperties.embeddingDimensions()).equals(existing.getEmbeddingDimensions());

                    if (unchanged) {
                        skipped++;
                        job.setSkippedFiles(skipped);
                        jobRepository.save(job);
                        continue;
                    }

                    KnowledgeDocument doc = (existing != null)
                            ? updateDocumentRecord(existing, item, actualSha256, actualSize)
                            : new KnowledgeDocument(
                                    item.documentId(),
                                    item.title(),
                                    item.organization(),
                                    DocumentCategory.fromSlugOrName(item.category()),
                                    DocumentFormat.fromString(item.format()),
                                    item.language(),
                                    item.originalUrl(),
                                    item.localPath(),
                                    item.publicationDate(),
                                    item.license(),
                                    actualSha256,
                                    actualSize,
                                    false
                            );

                    ingestSingleDocument(doc, filePath, existing != null && !forceReindex);
                    processed++;
                    job.setProcessedFiles(processed);
                    jobRepository.save(job);
                } catch (Exception ex) {
                    failed++;
                    log.error("Ingestion failed for document {}: {}", item.documentId(), ex.getMessage(), ex);
                    markDocumentFailed(item, ex.getMessage());
                    job.setFailedFiles(failed);
                    jobRepository.save(job);
                }
            }

            job.setStatus(failed > 0 ? JobStatus.COMPLETED_WITH_ERRORS : JobStatus.COMPLETED);
            job.setSummaryMessage(String.format(
                    "Ingestion finished: %d indexed, %d skipped (unchanged), %d failed out of %d total.",
                    processed, skipped, failed, items.size()
            ));
            job.setFinishedAt(Instant.now());
            jobRepository.save(job);
        } catch (Exception fatal) {
            log.error("Fatal error during ingestion job {}: {}", jobId, fatal.getMessage(), fatal);
            job.setStatus(JobStatus.FAILED);
            job.setSummaryMessage("Fatal ingestion error: " + fatal.getMessage());
            job.setFinishedAt(Instant.now());
            jobRepository.save(job);
        }
    }

    public KnowledgeDocument ingestSingleDocument(KnowledgeDocument doc, Path filePath, boolean deleteOldVectorsFirst) throws IOException {
        doc.setStatus(IngestionStatus.PROCESSING);
        doc.setErrorMessage(null);
        doc = documentRepository.save(doc);

        if (deleteOldVectorsFirst) {
            vectorStoreAdapter.deleteByDocumentCode(doc.getDocumentCode());
        }

        DocumentLoader loader = loaderRegistry.getLoader(doc.getFormat());
        List<ExtractedSegment> segments = loader.load(filePath, doc);
        List<Document> chunks = chunker.chunk(segments, doc);

        if (chunks.isEmpty()) {
            doc.setStatus(IngestionStatus.FAILED);
            doc.setErrorMessage("No substantive text chunks could be extracted from document");
            documentRepository.save(doc);
            throw new IOException("No substantive text extracted from " + doc.getDocumentCode());
        }

        vectorStoreAdapter.upsertChunks(chunks);

        doc.setStatus(IngestionStatus.INDEXED);
        doc.setChunkCount(chunks.size());
        doc.setEmbeddingModel(ragProperties.embeddingModelName());
        doc.setEmbeddingDimensions(ragProperties.embeddingDimensions());
        doc.setIngestedAt(Instant.now());
        doc.setErrorMessage(null);
        return documentRepository.save(doc);
    }

    private KnowledgeDocument updateDocumentRecord(
            KnowledgeDocument existing,
            SourcesManifestDto.ManifestSourceItem item,
            String sha256,
            long size
    ) {
        existing.setTitle(item.title());
        existing.setOrganization(item.organization());
        existing.setCategory(DocumentCategory.fromSlugOrName(item.category()));
        existing.setFormat(DocumentFormat.fromString(item.format()));
        existing.setLanguage(item.language());
        existing.setOriginalUrl(item.originalUrl());
        existing.setLocalPath(item.localPath());
        existing.setPublicationDate(item.publicationDate());
        existing.setLicense(item.license());
        existing.setSha256Hash(sha256);
        existing.setFileSizeBytes(size);
        return existing;
    }

    private void markDocumentFailed(SourcesManifestDto.ManifestSourceItem item, String message) {
        documentRepository.findByDocumentCode(item.documentId()).ifPresent(doc -> {
            doc.setStatus(IngestionStatus.FAILED);
            doc.setErrorMessage(message != null ? message.substring(0, Math.min(1000, message.length())) : "Unknown error");
            documentRepository.save(doc);
        });
    }
}
