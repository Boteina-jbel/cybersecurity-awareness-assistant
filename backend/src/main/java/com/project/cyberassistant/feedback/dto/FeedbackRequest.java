package com.project.cyberassistant.feedback.dto;

import com.project.cyberassistant.feedback.entity.FeedbackRating;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record FeedbackRequest(
        @NotNull(message = "Message ID is required")
        UUID messageId,

        @NotNull(message = "Rating is required (HELPFUL or NOT_HELPFUL)")
        FeedbackRating rating,

        @Size(max = 500, message = "Comment cannot exceed 500 characters")
        String comment
) {
}
