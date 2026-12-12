package com.project.cyberassistant.knowledge.dto;

public record DailyTipDto(
        String title,
        String content,
        String category,
        String sourceOrganization,
        String sourceUrl
) {
}
