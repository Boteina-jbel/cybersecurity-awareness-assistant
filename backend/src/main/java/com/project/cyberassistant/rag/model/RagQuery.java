package com.project.cyberassistant.rag.model;

import com.project.cyberassistant.conversation.entity.Message;
import com.project.cyberassistant.document.entity.DocumentCategory;

import java.util.List;

public record RagQuery(
        String question,
        List<Message> recentHistory,
        DocumentCategory categoryFilter,
        String language
) {
}
