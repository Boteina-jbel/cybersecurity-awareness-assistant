package com.project.cyberassistant.conversation.dto;

import com.project.cyberassistant.conversation.entity.Message;
import com.project.cyberassistant.conversation.entity.MessageRole;
import com.project.cyberassistant.feedback.entity.FeedbackRating;
import com.project.cyberassistant.rag.model.CitationDto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MessageDto(
        UUID id,
        MessageRole role,
        String content,
        boolean grounded,
        String modelUsed,
        List<CitationDto> citations,
        FeedbackRating userFeedback,
        Instant createdAt
) {
    public static MessageDto from(Message message, FeedbackRating userFeedback) {
        List<CitationDto> citations = message.getCitations().stream()
                .map(c -> new CitationDto(
                        c.getDocumentCode(),
                        c.getTitle(),
                        c.getOrganization(),
                        c.getOriginalUrl(),
                        c.getPageOrSection(),
                        c.getRelevanceScore()
                ))
                .toList();
        return new MessageDto(
                message.getId(),
                message.getRole(),
                message.getContent(),
                message.isGrounded(),
                message.getModelUsed(),
                citations,
                userFeedback,
                message.getCreatedAt()
        );
    }
}
