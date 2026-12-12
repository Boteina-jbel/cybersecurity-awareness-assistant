package com.project.cyberassistant.admin.controller;

import com.project.cyberassistant.admin.dto.RagEvaluationRequest;
import com.project.cyberassistant.admin.dto.RagEvaluationResponse;
import com.project.cyberassistant.common.constants.ApiPaths;
import com.project.cyberassistant.rag.model.RagQuery;
import com.project.cyberassistant.rag.model.RagResult;
import com.project.cyberassistant.rag.service.RagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Restricted ROLE_ADMIN endpoint for external RAGAS evaluation.
 * Executes the exact production RagService pipeline without persisting
 * synthetic evaluation turns into user conversation tables and without
 * altering the mobile ChatResponse contract.
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/evaluation")
@PreAuthorize("hasRole('ADMIN')")
@Tag(
        name = "Admin - RAG Evaluation",
        description = "ROLE_ADMIN endpoint returning the live RAG answer and exact retrieved ChromaDB contexts for RAGAS evaluation"
)
public class AdminEvaluationController {

    private final RagService ragService;

    public AdminEvaluationController(RagService ragService) {
        this.ragService = ragService;
    }

    @PostMapping("/query")
    @Operation(summary = "Run a stateless single-turn query through the live RAG pipeline and return answer + retrieved contexts")
    public ResponseEntity<RagEvaluationResponse> evaluateQuery(@Valid @RequestBody RagEvaluationRequest request) {
        String trimmedQuestion = request.question().trim();
        long startNanos = System.nanoTime();

        RagResult result = ragService.answerQuestion(new RagQuery(
                trimmedQuestion,
                List.of(),
                request.category(),
                request.language()
        ));

        long latencyMs = (System.nanoTime() - startNanos) / 1_000_000L;
        return ResponseEntity.ok(RagEvaluationResponse.from(trimmedQuestion, result, latencyMs));
    }
}
