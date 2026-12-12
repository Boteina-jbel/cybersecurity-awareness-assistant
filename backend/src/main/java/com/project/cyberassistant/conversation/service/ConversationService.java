package com.project.cyberassistant.conversation.service;

import com.project.cyberassistant.common.exception.ResourceNotFoundException;
import com.project.cyberassistant.common.response.PageResponse;
import com.project.cyberassistant.conversation.dto.ConversationSummaryDto;
import com.project.cyberassistant.conversation.dto.MessageDto;
import com.project.cyberassistant.conversation.entity.Conversation;
import com.project.cyberassistant.conversation.entity.Message;
import com.project.cyberassistant.conversation.entity.MessageCitation;
import com.project.cyberassistant.conversation.entity.MessageRole;
import com.project.cyberassistant.conversation.repository.ConversationRepository;
import com.project.cyberassistant.conversation.repository.MessageRepository;
import com.project.cyberassistant.feedback.entity.Feedback;
import com.project.cyberassistant.feedback.entity.FeedbackRating;
import com.project.cyberassistant.feedback.repository.FeedbackRepository;
import com.project.cyberassistant.rag.model.CitationDto;
import com.project.cyberassistant.rag.model.RagResult;
import com.project.cyberassistant.user.entity.User;
import com.project.cyberassistant.user.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final FeedbackRepository feedbackRepository;
    private final UserService userService;

    public ConversationService(
            ConversationRepository conversationRepository,
            MessageRepository messageRepository,
            FeedbackRepository feedbackRepository,
            UserService userService
    ) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.feedbackRepository = feedbackRepository;
        this.userService = userService;
    }

    @Transactional
    public Conversation getOrCreateConversation(UUID userId, UUID conversationId, String firstQuestion, String language) {
        if (conversationId != null) {
            return conversationRepository.findByIdAndUserId(conversationId, userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        }
        User user = userService.getById(userId);
        String effectiveLang = (language != null && !language.isBlank()) ? language.toLowerCase() : user.getPreferredLanguage();
        String title = buildTitleFromQuestion(firstQuestion);
        return conversationRepository.save(new Conversation(user, title, effectiveLang));
    }

    @Transactional(readOnly = true)
    public List<Message> getBoundedRecentHistory(UUID conversationId, int maxMessages) {
        List<Message> descending = messageRepository.findByConversationIdOrderByCreatedAtDesc(
                conversationId,
                PageRequest.of(0, maxMessages)
        );
        List<Message> chronological = new ArrayList<>(descending);
        Collections.reverse(chronological);
        return chronological;
    }

    @Transactional
    public SavedExchange saveExchange(Conversation conversation, String question, RagResult ragResult) {
        Message userMsg = messageRepository.save(
                new Message(conversation, MessageRole.USER, question, false, null)
        );

        Message assistantMsg = new Message(
                conversation,
                MessageRole.ASSISTANT,
                ragResult.answer(),
                ragResult.grounded(),
                ragResult.modelUsed()
        );
        for (CitationDto c : ragResult.citations()) {
            assistantMsg.addCitation(new MessageCitation(
                    c.documentCode(),
                    c.title(),
                    c.organization(),
                    c.originalUrl(),
                    c.pageOrSection(),
                    c.relevanceScore()
            ));
        }
        assistantMsg = messageRepository.save(assistantMsg);

        conversation.touch();
        conversationRepository.save(conversation);
        return new SavedExchange(userMsg, assistantMsg);
    }

    @Transactional(readOnly = true)
    public PageResponse<ConversationSummaryDto> listUserConversations(UUID userId, String search, Pageable pageable) {
        Page<Conversation> page = (search != null && !search.isBlank())
                ? conversationRepository.findByUserIdAndTitleContainingIgnoreCaseOrderByUpdatedAtDesc(userId, search.trim(), pageable)
                : conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId, pageable);

        Page<ConversationSummaryDto> dtoPage = page.map(conv -> {
            long count = messageRepository.countByConversationId(conv.getId());
            List<Message> latest = messageRepository.findByConversationIdOrderByCreatedAtDesc(conv.getId(), PageRequest.of(0, 1));
            String preview = latest.isEmpty() ? "" : truncate(latest.getFirst().getContent(), 120);
            return new ConversationSummaryDto(
                    conv.getId(),
                    conv.getTitle(),
                    conv.getLanguage(),
                    count,
                    preview,
                    conv.getCreatedAt(),
                    conv.getUpdatedAt()
            );
        });
        return PageResponse.from(dtoPage);
    }

    @Transactional(readOnly = true)
    public ConversationSummaryDto getConversationSummary(UUID userId, UUID conversationId) {
        Conversation conv = conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        long count = messageRepository.countByConversationId(conv.getId());
        List<Message> latest = messageRepository.findByConversationIdOrderByCreatedAtDesc(conv.getId(), PageRequest.of(0, 1));
        String preview = latest.isEmpty() ? "" : truncate(latest.getFirst().getContent(), 120);
        return new ConversationSummaryDto(
                conv.getId(),
                conv.getTitle(),
                conv.getLanguage(),
                count,
                preview,
                conv.getCreatedAt(),
                conv.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<MessageDto> getConversationMessages(UUID userId, UUID conversationId) {
        Conversation conv = conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        List<Message> messages = messageRepository.findByConversationIdOrderByCreatedAtAsc(conv.getId());
        return messages.stream()
                .map(msg -> {
                    FeedbackRating rating = feedbackRepository.findByUserIdAndMessageId(userId, msg.getId())
                            .map(Feedback::getRating)
                            .orElse(null);
                    return MessageDto.from(msg, rating);
                })
                .toList();
    }

    @Transactional
    public void deleteConversation(UUID userId, UUID conversationId) {
        Conversation conv = conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        conversationRepository.delete(conv);
    }

    private String buildTitleFromQuestion(String question) {
        String clean = question == null ? "Cybersecurity Conversation" : question.trim().replaceAll("\\s+", " ");
        return clean.length() > 70 ? clean.substring(0, 67) + "..." : clean;
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return "";
        String clean = text.replaceAll("\\s+", " ").trim();
        return clean.length() > maxLen ? clean.substring(0, maxLen - 3) + "..." : clean;
    }

    public record SavedExchange(Message userMessage, Message assistantMessage) {
    }
}
