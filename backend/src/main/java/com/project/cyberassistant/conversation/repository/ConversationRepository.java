package com.project.cyberassistant.conversation.repository;

import com.project.cyberassistant.conversation.entity.Conversation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    Page<Conversation> findByUserIdOrderByUpdatedAtDesc(UUID userId, Pageable pageable);

    Page<Conversation> findByUserIdAndTitleContainingIgnoreCaseOrderByUpdatedAtDesc(
            UUID userId,
            String title,
            Pageable pageable
    );

    Optional<Conversation> findByIdAndUserId(UUID id, UUID userId);
}
