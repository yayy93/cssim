package com.cssim.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.cssim.model.AnswerOption;
import com.cssim.model.Scenario;
import com.cssim.model.UserResponse;

/**
 * FR-7 and FR-9: the Java business logic that decides whether an answer is correct and
 * what it is worth. Deliberately free of database and web concerns so it can be unit
 * tested on its own.
 */
@Service
public class ScoringService {

    /** The outcome of grading one answer. */
    public record Grade(boolean correct, int pointsAwarded, String correctOptionId, String explanation) {
    }

    /**
     * Grades a single answer.
     *
     * @param scenario         the scenario being answered
     * @param selectedOptionId the option id the student picked
     * @return the grade; an unknown or missing option id simply scores zero
     */
    public Grade grade(Scenario scenario, String selectedOptionId) {
        AnswerOption correctOption = scenario.correctOption();
        String correctOptionId = correctOption == null ? null : correctOption.getId();

        boolean correct = correctOptionId != null && correctOptionId.equals(selectedOptionId);
        int points = correct ? scenario.getPoints() : 0;

        return new Grade(correct, points, correctOptionId, scenario.getExplanation());
    }

    /** Sums the points already awarded within an attempt. */
    public int totalScore(List<UserResponse> responses) {
        return responses.stream().mapToInt(UserResponse::getPointsAwarded).sum();
    }

    /** Total points obtainable across a set of scenarios. */
    public int maxScore(List<Scenario> scenarios) {
        return scenarios.stream().mapToInt(Scenario::getPoints).sum();
    }

    /** Score as a whole-number percentage; zero when nothing is obtainable. */
    public int percentage(int score, int maxScore) {
        if (maxScore <= 0) {
            return 0;
        }
        return Math.round((score * 100f) / maxScore);
    }

    /** Plain-language band shown on the results screen. */
    public String performanceBand(int percentage) {
        if (percentage >= 90) {
            return "Excellent";
        }
        if (percentage >= 75) {
            return "Proficient";
        }
        if (percentage >= 50) {
            return "Developing";
        }
        return "Needs review";
    }
}
