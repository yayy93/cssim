package com.cssim.web.dto;

/** FR-8: what the student sees immediately after answering one scenario. */
public record FeedbackDto(
        boolean correct,
        int pointsAwarded,
        String correctOptionId,
        String explanation,
        int runningScore,
        int answeredCount,
        int totalScenarios,
        boolean allScenariosAnswered) {
}
