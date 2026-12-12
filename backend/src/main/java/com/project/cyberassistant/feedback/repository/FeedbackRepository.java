package com.project.cyberassistant.feedback.repository;

import com.project.cyberassistant.feedback.entity.Feedback;
import com.project.cyberassistant.feedback.entity.FeedbackRating;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface FeedbackRepository extends JpaRepository<Feedback, UUID> {

    Optional<Feedback> findByUserIdAndMessageId(UUID userId, UUID messageId);

    long countByRating(FeedbackRating rating);
}
