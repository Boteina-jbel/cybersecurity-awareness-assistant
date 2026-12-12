package com.project.cyberassistant.feedback.controller;

import com.project.cyberassistant.common.constants.ApiPaths;
import com.project.cyberassistant.feedback.dto.FeedbackRequest;
import com.project.cyberassistant.feedback.dto.FeedbackResponse;
import com.project.cyberassistant.feedback.service.FeedbackService;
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
@RequestMapping(ApiPaths.FEEDBACK)
@Tag(name = "Feedback", description = "Rate helpfulness of AI assistant responses")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping
    @Operation(summary = "Submit or update helpfulness feedback for an assistant message")
    public ResponseEntity<FeedbackResponse> submit(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody FeedbackRequest request
    ) {
        return ResponseEntity.ok(feedbackService.submitFeedback(principal.getId(), request));
    }
}
