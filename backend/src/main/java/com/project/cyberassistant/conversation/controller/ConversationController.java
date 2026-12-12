package com.project.cyberassistant.conversation.controller;

import com.project.cyberassistant.common.constants.ApiPaths;
import com.project.cyberassistant.common.response.PageResponse;
import com.project.cyberassistant.conversation.dto.ConversationSummaryDto;
import com.project.cyberassistant.conversation.dto.MessageDto;
import com.project.cyberassistant.conversation.service.ConversationService;
import com.project.cyberassistant.security.userdetails.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiPaths.CONVERSATIONS)
@Tag(name = "Conversations", description = "Manage personal cybersecurity chat conversations and message history")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @GetMapping
    @Operation(summary = "List authenticated user's conversations with optional title search")
    public ResponseEntity<PageResponse<ConversationSummaryDto>> listConversations(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 50);
        return ResponseEntity.ok(
                conversationService.listUserConversations(principal.getId(), search, PageRequest.of(Math.max(page, 0), safeSize))
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get metadata for a single conversation")
    public ResponseEntity<ConversationSummaryDto> getConversation(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(conversationService.getConversationSummary(principal.getId(), id));
    }

    @GetMapping("/{id}/messages")
    @Operation(summary = "Get chronological messages and citations for a conversation")
    public ResponseEntity<List<MessageDto>> getMessages(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(conversationService.getConversationMessages(principal.getId(), id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a conversation and all its messages")
    public ResponseEntity<Void> deleteConversation(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id
    ) {
        conversationService.deleteConversation(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
