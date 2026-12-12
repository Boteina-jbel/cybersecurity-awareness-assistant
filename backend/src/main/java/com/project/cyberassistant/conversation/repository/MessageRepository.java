package com.project.cyberassistant.conversation.repository;

import com.project.cyberassistant.conversation.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    List<Message> findByConversationIdOrderByCreatedAtAsc(UUID conversationId);

    List<Message> findByConversationIdOrderByCreatedAtDesc(UUID conversationId, Pageable pageable);

    long countByConversationId(UUID conversationId);

    @Query("SELECT m FROM Message m JOIN m.conversation c WHERE m.id = :messageId AND c.user.id = :userId")
    Optional<Message> findByIdAndOwnerUserId(@Param("messageId") UUID messageId, @Param("userId") UUID userId);
}
