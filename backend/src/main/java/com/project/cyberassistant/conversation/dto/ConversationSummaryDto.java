package com.project.cyberassistant.conversation.dto;

import java.time.Instant;
import java.util.UUID;

public record ConversationSummaryDto(
        UUID id,
        String title,
        String language,
        long messageCount,
        String lastMessagePreview,
        Instant createdAt,
        Instant updatedAt
) {
}
