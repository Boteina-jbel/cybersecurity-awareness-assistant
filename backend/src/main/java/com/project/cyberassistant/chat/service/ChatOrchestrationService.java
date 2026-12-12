package com.project.cyberassistant.chat.service;

import com.project.cyberassistant.chat.dto.ChatRequest;
import com.project.cyberassistant.chat.dto.ChatResponse;
import com.project.cyberassistant.config.RagProperties;
import com.project.cyberassistant.conversation.entity.Conversation;
import com.project.cyberassistant.conversation.entity.Message;
import com.project.cyberassistant.conversation.service.ConversationService;
import com.project.cyberassistant.rag.model.RagQuery;
import com.project.cyberassistant.rag.model.RagResult;
import com.project.cyberassistant.rag.service.RagService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ChatOrchestrationService {

    private final ConversationService conversationService;
    private final RagService ragService;
    private final RagProperties ragProperties;

    public ChatOrchestrationService(
            ConversationService conversationService,
            RagService ragService,
            RagProperties ragProperties
    ) {
        this.conversationService = conversationService;
        this.ragService = ragService;
        this.ragProperties = ragProperties;
    }

    public ChatResponse handleQuestion(UUID userId, ChatRequest request) {
        Conversation conversation = conversationService.getOrCreateConversation(
                userId,
                request.conversationId(),
                request.question(),
                request.language()
        );

        List<Message> recentHistory = conversationService.getBoundedRecentHistory(
                conversation.getId(),
                ragProperties.maxHistoryMessages()
        );

        String effectiveLang = (request.language() != null && !request.language().isBlank())
                ? request.language()
                : conversation.getLanguage();

        RagResult ragResult = ragService.answerQuestion(
                new RagQuery(request.question().trim(), recentHistory, request.category(), effectiveLang)
        );

        ConversationService.SavedExchange saved = conversationService.saveExchange(
                conversation,
                request.question().trim(),
                ragResult
        );

        return new ChatResponse(
                conversation.getId(),
                saved.userMessage().getId(),
                saved.assistantMessage().getId(),
                ragResult.answer(),
                ragResult.grounded(),
                ragResult.status(),
                ragResult.modelUsed(),
                ragResult.citations(),
                saved.assistantMessage().getCreatedAt()
        );
    }
}
