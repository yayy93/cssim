package com.cssim.web.dto;

import java.time.Instant;

public record LabProgressDto(
        String labId,
        String labTitle,
        int attempts,
        int bestScore,
        int maxScore,
        int bestPercentage,
        Instant lastCompletedAt) {
}
