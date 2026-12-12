package com.project.cyberassistant.document.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "knowledge_documents")
public class KnowledgeDocument {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "document_code", nullable = false, unique = true, length = 64)
    private String documentCode;

    @Column(name = "title", nullable = false, length = 300)
    private String title;

    @Column(name = "organization", nullable = false, length = 160)
    private String organization;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 64)
    private DocumentCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "format", nullable = false, length = 16)
    private DocumentFormat format;

    @Column(name = "language", nullable = false, length = 10)
    private String language;

    @Column(name = "original_url", nullable = false, columnDefinition = "TEXT")
    private String originalUrl;

    @Column(name = "local_path", nullable = false, columnDefinition = "TEXT")
    private String localPath;

    @Column(name = "publication_date", length = 32)
    private String publicationDate;

    @Column(name = "license", length = 200)
    private String license;

    @Column(name = "sha256_hash", nullable = false, length = 64)
    private String sha256Hash;

    @Column(name = "file_size_bytes", nullable = false)
    private long fileSizeBytes;

    @Column(name = "chunk_count", nullable = false)
    private int chunkCount;

    @Column(name = "embedding_model", length = 100)
    private String embeddingModel;

    @Column(name = "embedding_dimensions")
    private Integer embeddingDimensions;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private IngestionStatus status;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "admin_uploaded", nullable = false)
    private boolean adminUploaded;

    @Column(name = "ingested_at")
    private Instant ingestedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected KnowledgeDocument() {
    }

    public KnowledgeDocument(
            String documentCode,
            String title,
            String organization,
            DocumentCategory category,
            DocumentFormat format,
            String language,
            String originalUrl,
            String localPath,
            String publicationDate,
            String license,
            String sha256Hash,
            long fileSizeBytes,
            boolean adminUploaded
    ) {
        this.id = UUID.randomUUID();
        this.documentCode = documentCode;
        this.title = title;
        this.organization = organization;
        this.category = category;
        this.format = format;
        this.language = language;
        this.originalUrl = originalUrl;
        this.localPath = localPath;
        this.publicationDate = publicationDate;
        this.license = license;
        this.sha256Hash = sha256Hash;
        this.fileSizeBytes = fileSizeBytes;
        this.adminUploaded = adminUploaded;
        this.status = IngestionStatus.PENDING;
        this.chunkCount = 0;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getDocumentCode() { return documentCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getOrganization() { return organization; }
    public void setOrganization(String organization) { this.organization = organization; }
    public DocumentCategory getCategory() { return category; }
    public void setCategory(DocumentCategory category) { this.category = category; }
    public DocumentFormat getFormat() { return format; }
    public void setFormat(DocumentFormat format) { this.format = format; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getOriginalUrl() { return originalUrl; }
    public void setOriginalUrl(String originalUrl) { this.originalUrl = originalUrl; }
    public String getLocalPath() { return localPath; }
    public void setLocalPath(String localPath) { this.localPath = localPath; }
    public String getPublicationDate() { return publicationDate; }
    public void setPublicationDate(String publicationDate) { this.publicationDate = publicationDate; }
    public String getLicense() { return license; }
    public void setLicense(String license) { this.license = license; }
    public String getSha256Hash() { return sha256Hash; }
    public void setSha256Hash(String sha256Hash) { this.sha256Hash = sha256Hash; }
    public long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }
    public int getChunkCount() { return chunkCount; }
    public void setChunkCount(int chunkCount) { this.chunkCount = chunkCount; }
    public String getEmbeddingModel() { return embeddingModel; }
    public void setEmbeddingModel(String embeddingModel) { this.embeddingModel = embeddingModel; }
    public Integer getEmbeddingDimensions() { return embeddingDimensions; }
    public void setEmbeddingDimensions(Integer embeddingDimensions) { this.embeddingDimensions = embeddingDimensions; }
    public IngestionStatus getStatus() { return status; }
    public void setStatus(IngestionStatus status) { this.status = status; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public boolean isAdminUploaded() { return adminUploaded; }
    public Instant getIngestedAt() { return ingestedAt; }
    public void setIngestedAt(Instant ingestedAt) { this.ingestedAt = ingestedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
