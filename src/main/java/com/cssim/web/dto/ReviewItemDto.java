package com.cssim.web.dto;

public record ReviewItemDto(
        String scenarioId,
        String title,
        String selectedOptionText,
        String correctOptionText,
        boolean correct,
        int pointsAwarded,
        String explanation) {
}
