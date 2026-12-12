package com.project.cyberassistant.feedback.dto;

import com.project.cyberassistant.feedback.entity.Feedback;
import com.project.cyberassistant.feedback.entity.FeedbackRating;

import java.time.Instant;
import java.util.UUID;

public record FeedbackResponse(
        UUID id,
        UUID messageId,
        FeedbackRating rating,
        String comment,
        Instant updatedAt
) {
    public static FeedbackResponse from(Feedback feedback) {
        return new FeedbackResponse(
                feedback.getId(),
                feedback.getMessage().getId(),
                feedback.getRating(),
                feedback.getComment(),
                feedback.getUpdatedAt()
        );
    }
}
