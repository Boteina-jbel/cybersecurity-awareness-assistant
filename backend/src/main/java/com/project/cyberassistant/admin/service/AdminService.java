package com.project.cyberassistant.admin.service;

import com.project.cyberassistant.admin.dto.AdminStatsDto;
import com.project.cyberassistant.admin.dto.AdminUserDto;
import com.project.cyberassistant.common.exception.BadRequestException;
import com.project.cyberassistant.common.exception.ResourceNotFoundException;
import com.project.cyberassistant.common.response.PageResponse;
import com.project.cyberassistant.conversation.repository.ConversationRepository;
import com.project.cyberassistant.document.entity.DocumentCategory;
import com.project.cyberassistant.document.entity.IngestionStatus;
import com.project.cyberassistant.document.repository.KnowledgeDocumentRepository;
import com.project.cyberassistant.feedback.entity.FeedbackRating;
import com.project.cyberassistant.feedback.repository.FeedbackRepository;
import com.project.cyberassistant.user.entity.User;
import com.project.cyberassistant.user.repository.RefreshTokenRepository;
import com.project.cyberassistant.user.repository.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class AdminService {

    private final KnowledgeDocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final ConversationRepository conversationRepository;
    private final FeedbackRepository feedbackRepository;

    public AdminService(
            KnowledgeDocumentRepository documentRepository,
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            ConversationRepository conversationRepository,
            FeedbackRepository feedbackRepository
    ) {
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.conversationRepository = conversationRepository;
        this.feedbackRepository = feedbackRepository;
    }

    @Transactional(readOnly = true)
    public AdminStatsDto getStatistics() {
        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (DocumentCategory cat : DocumentCategory.values()) {
            byCategory.put(cat.name(), documentRepository.countByCategoryAndStatus(cat, IngestionStatus.INDEXED));
        }
        return new AdminStatsDto(
                documentRepository.count(),
                documentRepository.countByStatus(IngestionStatus.INDEXED),
                documentRepository.countByStatus(IngestionStatus.FAILED),
                documentRepository.sumIndexedChunkCount(),
                byCategory,
                userRepository.count(),
                conversationRepository.count(),
                feedbackRepository.countByRating(FeedbackRating.HELPFUL),
                feedbackRepository.countByRating(FeedbackRating.NOT_HELPFUL)
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminUserDto> listUsers(Pageable pageable) {
        return PageResponse.from(userRepository.findAll(pageable).map(AdminUserDto::from));
    }

    @Transactional
    public AdminUserDto updateUserEnabledStatus(UUID targetUserId, UUID adminUserId, boolean enabled) {
        if (targetUserId.equals(adminUserId) && !enabled) {
            throw new BadRequestException("Administrators cannot disable their own account");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + targetUserId));
        user.setEnabled(enabled);
        user = userRepository.save(user);
        if (!enabled) {
            refreshTokenRepository.revokeAllByUserId(targetUserId);
        }
        return AdminUserDto.from(user);
    }
}
