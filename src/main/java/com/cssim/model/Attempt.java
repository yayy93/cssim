package com.cssim.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * One run of one lab by one user. Responses are embedded so that a student's whole
 * attempt is written and read as a single document.
 */
@Document(collection = "attempts")
public class Attempt {

    @Id
    private String id;

    @Indexed
    private String userId;

    private String labId;

    /** Denormalised so the progress screen does not need to join back to labs. */
    private String labTitle;

    private AttemptStatus status = AttemptStatus.IN_PROGRESS;

    private int score;

    /** Total points obtainable in this lab, captured when the attempt started. */
    private int maxScore;

    private int totalScenarios;

    private Instant startTime = Instant.now();

    private Instant completionTime;

    private List<UserResponse> responses = new ArrayList<>();

    public Attempt() {
    }

    public Attempt(String userId, Lab lab, int maxScore, int totalScenarios) {
        this.userId = userId;
        this.labId = lab.getId();
        this.labTitle = lab.getTitle();
        this.maxScore = maxScore;
        this.totalScenarios = totalScenarios;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getLabId() {
        return labId;
    }

    public void setLabId(String labId) {
        this.labId = labId;
    }

    public String getLabTitle() {
        return labTitle;
    }

    public void setLabTitle(String labTitle) {
        this.labTitle = labTitle;
    }

    public AttemptStatus getStatus() {
        return status;
    }

    public void setStatus(AttemptStatus status) {
        this.status = status;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public int getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(int maxScore) {
        this.maxScore = maxScore;
    }

    public int getTotalScenarios() {
        return totalScenarios;
    }

    public void setTotalScenarios(int totalScenarios) {
        this.totalScenarios = totalScenarios;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public void setStartTime(Instant startTime) {
        this.startTime = startTime;
    }

    public Instant getCompletionTime() {
        return completionTime;
    }

    public void setCompletionTime(Instant completionTime) {
        this.completionTime = completionTime;
    }

    public List<UserResponse> getResponses() {
        return responses;
    }

    public void setResponses(List<UserResponse> responses) {
        this.responses = responses == null ? new ArrayList<>() : responses;
    }

    public boolean hasAnswered(String scenarioId) {
        return responses.stream().anyMatch(r -> r.getScenarioId().equals(scenarioId));
    }

    public int correctCount() {
        return (int) responses.stream().filter(UserResponse::isCorrect).count();
    }
}
