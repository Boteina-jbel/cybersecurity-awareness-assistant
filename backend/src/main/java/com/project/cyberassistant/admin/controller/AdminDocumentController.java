package com.project.cyberassistant.admin.controller;

import com.project.cyberassistant.admin.dto.AdminStatsDto;
import com.project.cyberassistant.admin.service.AdminService;
import com.project.cyberassistant.common.constants.ApiPaths;
import com.project.cyberassistant.common.response.PageResponse;
import com.project.cyberassistant.document.dto.DocumentUploadMetadata;
import com.project.cyberassistant.document.dto.IngestionJobDto;
import com.project.cyberassistant.document.dto.IngestionTriggerRequest;
import com.project.cyberassistant.document.dto.KnowledgeDocumentDto;
import com.project.cyberassistant.document.entity.DocumentCategory;
import com.project.cyberassistant.document.entity.IngestionStatus;
import com.project.cyberassistant.document.service.DocumentIngestionService;
import com.project.cyberassistant.security.userdetails.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping(ApiPaths.ADMIN)
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Knowledge Base & Ingestion", description = "ROLE_ADMIN endpoints for managing documents, triggering ChromaDB ingestion, and viewing stats")
public class AdminDocumentController {

    private final DocumentIngestionService ingestionService;
    private final AdminService adminService;

    public AdminDocumentController(DocumentIngestionService ingestionService, AdminService adminService) {
        this.ingestionService = ingestionService;
        this.adminService = adminService;
    }

    @GetMapping("/documents")
    @Operation(summary = "List knowledge base documents with optional category and status filters")
    public ResponseEntity<PageResponse<KnowledgeDocumentDto>> listDocuments(
            @RequestParam(required = false) DocumentCategory category,
            @RequestParam(required = false) IngestionStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ResponseEntity.ok(
                ingestionService.listDocuments(category, status, PageRequest.of(Math.max(page, 0), safeSize))
        );
    }

    @PostMapping(value = "/documents/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload and immediately index a validated cybersecurity document")
    public ResponseEntity<KnowledgeDocumentDto> uploadDocument(
            @RequestPart("file") MultipartFile file,
            @Valid @RequestPart("metadata") DocumentUploadMetadata metadata
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ingestionService.uploadAndIngestDocument(file, metadata));
    }

    @PostMapping("/documents/ingest")
    @Operation(summary = "Trigger asynchronous idempotent ingestion of the corpus manifest (or full reindex)")
    public ResponseEntity<IngestionJobDto> triggerIngestion(
            @RequestBody(required = false) IngestionTriggerRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        boolean force = request != null && request.forceReindex();
        IngestionJobDto job = ingestionService.triggerManifestIngestion(force, principal.getEmail());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(job);
    }

    @GetMapping("/ingestion/status")
    @Operation(summary = "Get status of the most recent ingestion job")
    public ResponseEntity<IngestionJobDto> latestStatus() {
        return ResponseEntity.ok(ingestionService.getLatestJobStatus());
    }

    @GetMapping("/ingestion/status/{jobId}")
    @Operation(summary = "Get status of a specific ingestion job by ID")
    public ResponseEntity<IngestionJobDto> statusById(@PathVariable UUID jobId) {
        return ResponseEntity.ok(ingestionService.getJobStatus(jobId));
    }

    @DeleteMapping("/documents/{id}")
    @Operation(summary = "Delete a knowledge base document and remove its vectors from ChromaDB")
    public ResponseEntity<Void> deleteDocument(@PathVariable UUID id) {
        ingestionService.deleteDocumentAndVectors(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stats")
    @Operation(summary = "Get knowledge base, user, conversation, and feedback statistics")
    public ResponseEntity<AdminStatsDto> stats() {
        return ResponseEntity.ok(adminService.getStatistics());
    }
}
