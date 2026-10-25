package com.cssim.web.dto;

import java.util.List;

/** FR-11: everything the progress dashboard needs in one response. */
public record ProgressDto(
        String userId,
        String username,
        int totalAttempts,
        int completedAttempts,
        int labsCompleted,
        int totalScore,
        int totalPossible,
        int averagePercentage,
        String performanceBand,
        List<LabProgressDto> labProgress,
        List<TopicProgressDto> topicProgress,
        List<AttemptDto> recentAttempts) {
}
