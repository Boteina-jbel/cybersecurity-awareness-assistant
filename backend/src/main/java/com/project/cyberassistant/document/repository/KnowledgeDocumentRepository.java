package com.project.cyberassistant.document.repository;

import com.project.cyberassistant.document.entity.DocumentCategory;
import com.project.cyberassistant.document.entity.IngestionStatus;
import com.project.cyberassistant.document.entity.KnowledgeDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, UUID> {

    Optional<KnowledgeDocument> findByDocumentCode(String documentCode);

    Page<KnowledgeDocument> findByCategory(DocumentCategory category, Pageable pageable);

    Page<KnowledgeDocument> findByStatus(IngestionStatus status, Pageable pageable);

    List<KnowledgeDocument> findByStatus(IngestionStatus status);

    Page<KnowledgeDocument> findByCategoryAndStatus(DocumentCategory category, IngestionStatus status, Pageable pageable);

    long countByStatus(IngestionStatus status);

    long countByCategoryAndStatus(DocumentCategory category, IngestionStatus status);

    @Query("SELECT COALESCE(SUM(d.chunkCount), 0) FROM KnowledgeDocument d WHERE d.status = 'INDEXED'")
    long sumIndexedChunkCount();
}
