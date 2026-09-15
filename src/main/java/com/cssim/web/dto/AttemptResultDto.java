package com.cssim.web.dto;

import java.time.Instant;
import java.util.List;

/** The end-of-lab summary (use case step 11). */
public record AttemptResultDto(
        String attemptId,
        String labId,
        String labTitle,
        int score,
        int maxScore,
        int percentage,
        String performanceBand,
        int correctCount,
        int totalScenarios,
        Instant completionTime,
        List<ReviewItemDto> review) {
}
