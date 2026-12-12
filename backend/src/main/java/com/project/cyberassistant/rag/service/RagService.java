package com.project.cyberassistant.rag.service;

import com.project.cyberassistant.config.RagProperties;
import com.project.cyberassistant.rag.model.CitationDto;
import com.project.cyberassistant.rag.model.RagQuery;
import com.project.cyberassistant.rag.model.RagResult;
import com.project.cyberassistant.rag.model.RagStatus;
import com.project.cyberassistant.rag.model.RetrievedChunk;
import com.project.cyberassistant.rag.prompt.PromptBuilder;
import com.project.cyberassistant.rag.prompt.PromptGuardService;
import com.project.cyberassistant.rag.retrieval.CitationExtractor;
import com.project.cyberassistant.rag.retrieval.QueryContextualizer;
import com.project.cyberassistant.rag.retrieval.RetrievalService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Core Retrieval-Augmented Generation (RAG) orchestrator.
 * Enforces safety guardrails, query contextualization, ChromaDB vector retrieval,
 * relevance threshold verification, untrusted-context prompt isolation, and verified citations.
 */
@Service
public class RagService {

    private static final Logger log = LoggerFactory.getLogger(RagService.class);

    private final PromptGuardService promptGuardService;
    private final QueryContextualizer queryContextualizer;
    private final RetrievalService retrievalService;
    private final PromptBuilder promptBuilder;
    private final CitationExtractor citationExtractor;
    private final RagLlmClient llmClient;
    private final RagProperties ragProperties;

    public RagService(
            PromptGuardService promptGuardService,
            QueryContextualizer queryContextualizer,
            RetrievalService retrievalService,
            PromptBuilder promptBuilder,
            CitationExtractor citationExtractor,
            RagLlmClient llmClient,
            RagProperties ragProperties
    ) {
        this.promptGuardService = promptGuardService;
        this.queryContextualizer = queryContextualizer;
        this.retrievalService = retrievalService;
        this.promptBuilder = promptBuilder;
        this.citationExtractor = citationExtractor;
        this.llmClient = llmClient;
        this.ragProperties = ragProperties;
    }

    public RagResult answerQuestion(RagQuery query) {
        String effectiveLanguage = resolveLanguage(query.language(), query.question());

        // Gate 1: Reject malicious / offensive exploitation requests defensively
        if (promptGuardService.isOffensiveOrMalicious(query.question())) {
            log.info("Blocked offensive/malicious request cleanly via PromptGuardService");
            return new RagResult(
                    promptGuardService.buildSafeRefusalMessage(effectiveLanguage),
                    List.of(),
                    false,
                    RagStatus.REFUSED_SAFETY,
                    "safety-guard",
                    List.of()
            );
        }

        // Step 2: Contextualize follow-up questions with bounded conversation history
        String standaloneQuery = queryContextualizer.contextualize(query.question(), query.recentHistory());

        // Step 3: Semantic similarity retrieval from ChromaDB with threshold & optional category filter
        List<RetrievedChunk> retrievedChunks = retrievalService.retrieveRelevantChunks(
                standaloneQuery,
                query.categoryFilter()
        );

        // Gate 2: Insufficient-context / out-of-scope handling (zero hallucination fallback)
        if (retrievedChunks.isEmpty()) {
            log.info("No chunks met similarity threshold ({}) for query", ragProperties.similarityThreshold());
            return new RagResult(
                    promptGuardService.buildInsufficientContextMessage(effectiveLanguage),
                    List.of(),
                    false,
                    RagStatus.INSUFFICIENT_CONTEXT,
                    "none",
                    List.of()
            );
        }

        // Step 4: Assemble XML-isolated augmented prompt & call LLM
        String systemPrompt = promptBuilder.buildSystemPrompt(effectiveLanguage);
        String userPrompt = promptBuilder.buildUserPrompt(query.question(), retrievedChunks, query.recentHistory());
        String answer = llmClient.generate(systemPrompt, userPrompt);

        // Step 5: Extract verified citations directly from retrieved ChromaDB metadata
        List<CitationDto> citations = citationExtractor.extractVerifiedCitations(retrievedChunks);

        return new RagResult(
                answer,
                citations,
                true,
                RagStatus.GROUNDED,
                ragProperties.chatModelName(),
                retrievedChunks
        );
    }

    private String resolveLanguage(String preferredLanguage, String question) {
        if (question != null) {
            String lower = question.toLowerCase();
            if (lower.matches(".*\\b(comment|pourquoi|qu'est-ce|hame[cç]onnage|ran[cç]ongiciel|mot de passe|s[eé]curit[eé]|prot[eé]ger)\\b.*")) {
                return "fr";
            }
        }
        return "fr".equalsIgnoreCase(preferredLanguage) ? "fr" : "en";
    }
}
