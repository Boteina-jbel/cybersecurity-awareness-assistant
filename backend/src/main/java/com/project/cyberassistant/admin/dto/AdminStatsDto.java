package com.project.cyberassistant.admin.dto;

import java.util.Map;

public record AdminStatsDto(
        long totalDocuments,
        long indexedDocuments,
        long failedDocuments,
        long totalChunks,
        Map<String, Long> indexedDocumentsByCategory,
        long totalUsers,
        long totalConversations,
        long helpfulFeedbackCount,
        long notHelpfulFeedbackCount
) {
}
