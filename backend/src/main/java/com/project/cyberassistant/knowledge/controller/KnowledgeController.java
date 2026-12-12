package com.project.cyberassistant.knowledge.controller;

import com.project.cyberassistant.common.constants.ApiPaths;
import com.project.cyberassistant.document.entity.DocumentCategory;
import com.project.cyberassistant.knowledge.dto.CategoryOverviewDto;
import com.project.cyberassistant.knowledge.dto.DailyTipDto;
import com.project.cyberassistant.knowledge.dto.SuggestedPromptDto;
import com.project.cyberassistant.knowledge.service.KnowledgeExplorerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.KNOWLEDGE)
@Tag(name = "Knowledge Explorer", description = "Browse cybersecurity categories, daily security tips, and starter prompts")
public class KnowledgeController {

    private final KnowledgeExplorerService knowledgeExplorerService;

    public KnowledgeController(KnowledgeExplorerService knowledgeExplorerService) {
        this.knowledgeExplorerService = knowledgeExplorerService;
    }

    @GetMapping("/categories")
    @Operation(summary = "List all 6 cybersecurity knowledge categories with indexed document counts")
    public ResponseEntity<List<CategoryOverviewDto>> categories(@RequestParam(defaultValue = "en") String lang) {
        return ResponseEntity.ok(knowledgeExplorerService.getCategories(lang));
    }

    @GetMapping("/daily-tip")
    @Operation(summary = "Get today's grounded cybersecurity awareness tip")
    public ResponseEntity<DailyTipDto> dailyTip(@RequestParam(defaultValue = "en") String lang) {
        return ResponseEntity.ok(knowledgeExplorerService.getDailyTip(lang));
    }

    @GetMapping("/suggested-prompts")
    @Operation(summary = "Get curated cybersecurity starter questions")
    public ResponseEntity<List<SuggestedPromptDto>> suggestedPrompts(
            @RequestParam(defaultValue = "en") String lang,
            @RequestParam(required = false) DocumentCategory category
    ) {
        return ResponseEntity.ok(knowledgeExplorerService.getSuggestedPrompts(lang, category));
    }
}
