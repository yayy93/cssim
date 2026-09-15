package com.cssim.model;

import java.time.Instant;

/** A single graded answer, embedded in the {@link Attempt} it belongs to. */
public class UserResponse {

    private String scenarioId;

    private String selectedOptionId;

    private boolean correct;

    private int pointsAwarded;

    private Instant answeredAt = Instant.now();

    public UserResponse() {
    }

    public UserResponse(String scenarioId, String selectedOptionId, boolean correct, int pointsAwarded) {
        this.scenarioId = scenarioId;
        this.selectedOptionId = selectedOptionId;
        this.correct = correct;
        this.pointsAwarded = pointsAwarded;
    }

    public String getScenarioId() {
        return scenarioId;
    }

    public void setScenarioId(String scenarioId) {
        this.scenarioId = scenarioId;
    }

    public String getSelectedOptionId() {
        return selectedOptionId;
    }

    public void setSelectedOptionId(String selectedOptionId) {
        this.selectedOptionId = selectedOptionId;
    }

    public boolean isCorrect() {
        return correct;
    }

    public void setCorrect(boolean correct) {
        this.correct = correct;
    }

    public int getPointsAwarded() {
        return pointsAwarded;
    }

    public void setPointsAwarded(int pointsAwarded) {
        this.pointsAwarded = pointsAwarded;
    }

    public Instant getAnsweredAt() {
        return answeredAt;
    }

    public void setAnsweredAt(Instant answeredAt) {
        this.answeredAt = answeredAt;
    }
}
