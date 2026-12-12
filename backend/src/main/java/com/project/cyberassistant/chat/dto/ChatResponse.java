package com.project.cyberassistant.chat.dto;

import com.project.cyberassistant.rag.model.CitationDto;
import com.project.cyberassistant.rag.model.RagStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ChatResponse(
        UUID conversationId,
        UUID userMessageId,
        UUID assistantMessageId,
        String answer,
        boolean grounded,
        RagStatus status,
        String modelUsed,
        List<CitationDto> citations,
        Instant createdAt
) {
}
