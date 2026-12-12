package com.project.cyberassistant.chat.controller;

import com.project.cyberassistant.chat.dto.ChatRequest;
import com.project.cyberassistant.chat.dto.ChatResponse;
import com.project.cyberassistant.chat.service.ChatOrchestrationService;
import com.project.cyberassistant.common.constants.ApiPaths;
import com.project.cyberassistant.security.userdetails.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.CHAT)
@Tag(name = "AI Cybersecurity Chat (RAG)", description = "Ask grounded defensive cybersecurity questions powered by Spring AI + ChromaDB")
public class ChatController {

    private final ChatOrchestrationService chatOrchestrationService;

    public ChatController(ChatOrchestrationService chatOrchestrationService) {
        this.chatOrchestrationService = chatOrchestrationService;
    }

    @PostMapping("/ask")
    @Operation(summary = "Ask a cybersecurity question and receive a RAG-grounded answer with verified citations")
    public ResponseEntity<ChatResponse> ask(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ChatRequest request
    ) {
        return ResponseEntity.ok(chatOrchestrationService.handleQuestion(principal.getId(), request));
    }
}
