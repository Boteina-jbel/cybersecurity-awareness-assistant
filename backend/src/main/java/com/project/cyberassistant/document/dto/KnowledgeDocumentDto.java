package com.project.cyberassistant.document.dto;

import com.project.cyberassistant.document.entity.DocumentCategory;
import com.project.cyberassistant.document.entity.DocumentFormat;
import com.project.cyberassistant.document.entity.IngestionStatus;
import com.project.cyberassistant.document.entity.KnowledgeDocument;

import java.time.Instant;
import java.util.UUID;

public record KnowledgeDocumentDto(
        UUID id,
        String documentCode,
        String title,
        String organization,
        DocumentCategory category,
        DocumentFormat format,
        String language,
        String originalUrl,
        String publicationDate,
        String license,
        long fileSizeBytes,
        int chunkCount,
        String embeddingModel,
        IngestionStatus status,
        String errorMessage,
        boolean adminUploaded,
        Instant ingestedAt,
        Instant updatedAt
) {
    public static KnowledgeDocumentDto from(KnowledgeDocument doc) {
        return new KnowledgeDocumentDto(
                doc.getId(),
                doc.getDocumentCode(),
                doc.getTitle(),
                doc.getOrganization(),
                doc.getCategory(),
                doc.getFormat(),
                doc.getLanguage(),
                doc.getOriginalUrl(),
                doc.getPublicationDate(),
                doc.getLicense(),
                doc.getFileSizeBytes(),
                doc.getChunkCount(),
                doc.getEmbeddingModel(),
                doc.getStatus(),
                doc.getErrorMessage(),
                doc.isAdminUploaded(),
                doc.getIngestedAt(),
                doc.getUpdatedAt()
        );
    }
}
