package com.project.cyberassistant.document.service;

import com.project.cyberassistant.common.exception.ConflictException;
import com.project.cyberassistant.common.exception.InvalidFileUploadException;
import com.project.cyberassistant.common.exception.ResourceNotFoundException;
import com.project.cyberassistant.common.response.PageResponse;
import com.project.cyberassistant.config.IngestionProperties;
import com.project.cyberassistant.document.dto.DocumentUploadMetadata;
import com.project.cyberassistant.document.dto.IngestionJobDto;
import com.project.cyberassistant.document.dto.KnowledgeDocumentDto;
import com.project.cyberassistant.document.entity.DocumentCategory;
import com.project.cyberassistant.document.entity.DocumentFormat;
import com.project.cyberassistant.document.entity.IngestionJob;
import com.project.cyberassistant.document.entity.IngestionStatus;
import com.project.cyberassistant.document.entity.JobStatus;
import com.project.cyberassistant.document.entity.KnowledgeDocument;
import com.project.cyberassistant.document.ingestion.DocumentIngestionWorker;
import com.project.cyberassistant.document.processor.FileUploadValidator;
import com.project.cyberassistant.document.processor.Sha256ChecksumService;
import com.project.cyberassistant.document.repository.IngestionJobRepository;
import com.project.cyberassistant.document.repository.KnowledgeDocumentRepository;
import com.project.cyberassistant.rag.retrieval.VectorStoreAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class DocumentIngestionService {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestionService.class);

    private final KnowledgeDocumentRepository documentRepository;
    private final IngestionJobRepository jobRepository;
    private final DocumentIngestionWorker ingestionWorker;
    private final FileUploadValidator fileUploadValidator;
    private final Sha256ChecksumService checksumService;
    private final VectorStoreAdapter vectorStoreAdapter;
    private final IngestionProperties ingestionProperties;

    public DocumentIngestionService(
            KnowledgeDocumentRepository documentRepository,
            IngestionJobRepository jobRepository,
            DocumentIngestionWorker ingestionWorker,
            FileUploadValidator fileUploadValidator,
            Sha256ChecksumService checksumService,
            VectorStoreAdapter vectorStoreAdapter,
            IngestionProperties ingestionProperties
    ) {
        this.documentRepository = documentRepository;
        this.jobRepository = jobRepository;
        this.ingestionWorker = ingestionWorker;
        this.fileUploadValidator = fileUploadValidator;
        this.checksumService = checksumService;
        this.vectorStoreAdapter = vectorStoreAdapter;
        this.ingestionProperties = ingestionProperties;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void recoverInterruptedIngestionJobs() {
        List<IngestionJob> staleJobs = jobRepository.findByStatusIn(List.of(JobStatus.QUEUED, JobStatus.RUNNING));
        if (!staleJobs.isEmpty()) {
            Instant now = Instant.now();
            for (IngestionJob job : staleJobs) {
                job.setStatus(JobStatus.FAILED);
                job.setFinishedAt(now);
                job.setSummaryMessage("Interrupted by server restart; safe to re-run idempotent ingestion.");
            }
            jobRepository.saveAll(staleJobs);
            log.warn("Recovered {} stale ingestion job(s) left in QUEUED/RUNNING state after restart", staleJobs.size());
        }

        List<KnowledgeDocument> staleDocs = documentRepository.findByStatus(IngestionStatus.PROCESSING);
        if (!staleDocs.isEmpty()) {
            for (KnowledgeDocument doc : staleDocs) {
                doc.setStatus(IngestionStatus.FAILED);
                doc.setErrorMessage("Interrupted by server restart during processing");
            }
            documentRepository.saveAll(staleDocs);
            log.warn("Reset {} document(s) left in PROCESSING state after restart", staleDocs.size());
        }
    }

    public IngestionJobDto triggerManifestIngestion(boolean forceReindex, String triggeredBy) {
        if (jobRepository.existsByStatus(JobStatus.RUNNING)) {
            throw new ConflictException("A knowledge-base ingestion job is already running");
        }
        IngestionJob job = jobRepository.save(new IngestionJob(forceReindex, triggeredBy));
        ingestionWorker.executeManifestIngestion(job.getId(), forceReindex);
        return IngestionJobDto.from(job);
    }

    @Transactional(readOnly = true)
    public IngestionJobDto getLatestJobStatus() {
        return jobRepository.findTopByOrderByStartedAtDesc()
                .map(IngestionJobDto::from)
                .orElseThrow(() -> new ResourceNotFoundException("No ingestion jobs have been executed yet"));
    }

    @Transactional(readOnly = true)
    public IngestionJobDto getJobStatus(UUID jobId) {
        return jobRepository.findById(jobId)
                .map(IngestionJobDto::from)
                .orElseThrow(() -> new ResourceNotFoundException("Ingestion job not found: " + jobId));
    }

    @Transactional(readOnly = true)
    public PageResponse<KnowledgeDocumentDto> listDocuments(
            DocumentCategory category,
            IngestionStatus status,
            Pageable pageable
    ) {
        Page<KnowledgeDocument> page;
        if (category != null && status != null) {
            page = documentRepository.findByCategoryAndStatus(category, status, pageable);
        } else if (category != null) {
            page = documentRepository.findByCategory(category, pageable);
        } else if (status != null) {
            page = documentRepository.findByStatus(status, pageable);
        } else {
            page = documentRepository.findAll(pageable);
        }
        return PageResponse.from(page.map(KnowledgeDocumentDto::from));
    }

    public KnowledgeDocumentDto uploadAndIngestDocument(MultipartFile file, DocumentUploadMetadata meta) {
        DocumentFormat format = fileUploadValidator.validateAndDetectFormat(file);

        String originalName = file.getOriginalFilename();
        String extension = originalName != null && originalName.contains(".")
                ? originalName.substring(originalName.lastIndexOf('.')).toLowerCase()
                : "." + format.name().toLowerCase();

        String docCode = "UPLOAD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Path uploadsRoot = Path.of(ingestionProperties.uploadsDirectory()).toAbsolutePath().normalize();
        Path categoryDir = uploadsRoot.resolve(meta.category().getSlug()).normalize();
        Path targetFile = categoryDir.resolve(docCode + extension).normalize();

        if (!targetFile.startsWith(uploadsRoot)) {
            throw new InvalidFileUploadException(HttpStatus.BAD_REQUEST, "Invalid upload storage path");
        }

        try {
            Files.createDirectories(categoryDir);
            file.transferTo(targetFile);

            String sha256 = checksumService.computeFileSha256(targetFile);
            long sizeBytes = Files.size(targetFile);

            KnowledgeDocument doc = new KnowledgeDocument(
                    docCode,
                    meta.title().trim(),
                    meta.organization().trim(),
                    meta.category(),
                    format,
                    meta.language().toLowerCase(),
                    meta.originalUrl().trim(),
                    uploadsRoot.relativize(targetFile).toString().replace('\\', '/'),
                    meta.publicationDate(),
                    meta.license(),
                    sha256,
                    sizeBytes,
                    true
            );

            KnowledgeDocument indexed = ingestionWorker.ingestSingleDocument(doc, targetFile, false);
            return KnowledgeDocumentDto.from(indexed);
        } catch (IOException ex) {
            try { Files.deleteIfExists(targetFile); } catch (IOException ignored) {}
            throw new InvalidFileUploadException(HttpStatus.BAD_REQUEST, "Failed to process uploaded file: " + ex.getMessage());
        }
    }

    @Transactional
    public void deleteDocumentAndVectors(UUID id) {
        KnowledgeDocument doc = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Knowledge document not found: " + id));

        // Delete vectors in ChromaDB BEFORE committing PostgreSQL deletion to avoid orphan vectors
        vectorStoreAdapter.deleteByDocumentCode(doc.getDocumentCode());
        documentRepository.delete(doc);

        if (doc.isAdminUploaded()) {
            Path uploadsRoot = Path.of(ingestionProperties.uploadsDirectory()).toAbsolutePath().normalize();
            Path target = uploadsRoot.resolve(doc.getLocalPath()).normalize();
            if (target.startsWith(uploadsRoot)) {
                try {
                    Files.deleteIfExists(target);
                } catch (IOException e) {
                    log.warn("Could not delete uploaded file {}: {}", target, e.getMessage());
                }
            }
        }
    }
}
