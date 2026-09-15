package com.cssim.web.dto;

import java.time.Instant;

import com.cssim.model.Attempt;
import com.cssim.model.AttemptStatus;

public record AttemptDto(
        String id,
        String labId,
        String labTitle,
        AttemptStatus status,
        int score,
        int maxScore,
        int totalScenarios,
        int answeredCount,
        Instant startTime,
        Instant completionTime) {

    public static AttemptDto from(Attempt attempt) {
        return new AttemptDto(
                attempt.getId(),
                attempt.getLabId(),
                attempt.getLabTitle(),
                attempt.getStatus(),
                attempt.getScore(),
                attempt.getMaxScore(),
                attempt.getTotalScenarios(),
                attempt.getResponses().size(),
                attempt.getStartTime(),
                attempt.getCompletionTime());
    }
}
