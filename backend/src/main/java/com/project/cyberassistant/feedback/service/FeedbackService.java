package com.project.cyberassistant.feedback.service;

import com.project.cyberassistant.common.exception.BadRequestException;
import com.project.cyberassistant.common.exception.ResourceNotFoundException;
import com.project.cyberassistant.conversation.entity.Message;
import com.project.cyberassistant.conversation.entity.MessageRole;
import com.project.cyberassistant.conversation.repository.MessageRepository;
import com.project.cyberassistant.feedback.dto.FeedbackRequest;
import com.project.cyberassistant.feedback.dto.FeedbackResponse;
import com.project.cyberassistant.feedback.entity.Feedback;
import com.project.cyberassistant.feedback.repository.FeedbackRepository;
import com.project.cyberassistant.user.entity.User;
import com.project.cyberassistant.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final MessageRepository messageRepository;
    private final UserService userService;

    public FeedbackService(
            FeedbackRepository feedbackRepository,
            MessageRepository messageRepository,
            UserService userService
    ) {
        this.feedbackRepository = feedbackRepository;
        this.messageRepository = messageRepository;
        this.userService = userService;
    }

    @Transactional
    public FeedbackResponse submitFeedback(UUID userId, FeedbackRequest request) {
        Message message = messageRepository.findByIdAndOwnerUserId(request.messageId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Message not found"));

        if (message.getRole() != MessageRole.ASSISTANT) {
            throw new BadRequestException("Feedback can only be submitted on assistant responses");
        }

        Feedback feedback = feedbackRepository.findByUserIdAndMessageId(userId, message.getId())
                .map(existing -> {
                    existing.setRating(request.rating());
                    existing.setComment(request.comment());
                    return existing;
                })
                .orElseGet(() -> {
                    User user = userService.getById(userId);
                    return new Feedback(user, message, request.rating(), request.comment());
                });

        return FeedbackResponse.from(feedbackRepository.save(feedback));
    }
}
