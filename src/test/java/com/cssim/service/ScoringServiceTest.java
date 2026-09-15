package com.cssim.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.cssim.model.AnswerOption;
import com.cssim.model.Scenario;
import com.cssim.model.UserResponse;

class ScoringServiceTest {

    private ScoringService scoringService;

    @BeforeEach
    void setUp() {
        scoringService = new ScoringService();
    }

    private Scenario scenario(int points) {
        Scenario scenario = new Scenario();
        scenario.setPoints(points);
        scenario.setExplanation("Because the domain is a lookalike.");
        scenario.setOptions(List.of(
                new AnswerOption("phishing", "Phishing", true),
                new AnswerOption("legitimate", "Legitimate", false)));
        return scenario;
    }

    @Test
    void awardsFullPointsForTheCorrectOption() {
        ScoringService.Grade grade = scoringService.grade(scenario(10), "phishing");

        assertThat(grade.correct()).isTrue();
        assertThat(grade.pointsAwarded()).isEqualTo(10);
        assertThat(grade.correctOptionId()).isEqualTo("phishing");
        assertThat(grade.explanation()).isEqualTo("Because the domain is a lookalike.");
    }

    @Test
    void awardsNoPointsForAnIncorrectOption() {
        ScoringService.Grade grade = scoringService.grade(scenario(10), "legitimate");

        assertThat(grade.correct()).isFalse();
        assertThat(grade.pointsAwarded()).isZero();
        // The correct answer is still returned so the student can be shown it.
        assertThat(grade.correctOptionId()).isEqualTo("phishing");
    }

    @Test
    void treatsAnUnknownOptionAsIncorrect() {
        assertThat(scoringService.grade(scenario(10), "not-an-option").correct()).isFalse();
        assertThat(scoringService.grade(scenario(10), null).correct()).isFalse();
    }

    @Test
    void scoresZeroWhenAScenarioHasNoCorrectOption() {
        Scenario broken = new Scenario();
        broken.setPoints(10);
        broken.setOptions(List.of(new AnswerOption("a", "A", false)));

        ScoringService.Grade grade = scoringService.grade(broken, "a");

        assertThat(grade.correct()).isFalse();
        assertThat(grade.correctOptionId()).isNull();
    }

    @Test
    void usesTheScenarioPointValueRatherThanAFixedOne() {
        assertThat(scoringService.grade(scenario(25), "phishing").pointsAwarded()).isEqualTo(25);
    }

    @Test
    void sumsAwardedPoints() {
        List<UserResponse> responses = List.of(
                new UserResponse("s1", "a", true, 10),
                new UserResponse("s2", "b", false, 0),
                new UserResponse("s3", "c", true, 15));

        assertThat(scoringService.totalScore(responses)).isEqualTo(25);
        assertThat(scoringService.totalScore(List.of())).isZero();
    }

    @Test
    void sumsObtainablePoints() {
        assertThat(scoringService.maxScore(List.of(scenario(10), scenario(15)))).isEqualTo(25);
    }

    @Test
    void calculatesPercentageAndGuardsAgainstDivisionByZero() {
        assertThat(scoringService.percentage(30, 50)).isEqualTo(60);
        assertThat(scoringService.percentage(0, 50)).isZero();
        assertThat(scoringService.percentage(50, 50)).isEqualTo(100);
        assertThat(scoringService.percentage(10, 0)).isZero();
        // 2/3 rounds to 67 rather than truncating to 66.
        assertThat(scoringService.percentage(2, 3)).isEqualTo(67);
    }

    @Test
    void bandsPerformanceAtTheDocumentedBoundaries() {
        assertThat(scoringService.performanceBand(100)).isEqualTo("Excellent");
        assertThat(scoringService.performanceBand(90)).isEqualTo("Excellent");
        assertThat(scoringService.performanceBand(89)).isEqualTo("Proficient");
        assertThat(scoringService.performanceBand(75)).isEqualTo("Proficient");
        assertThat(scoringService.performanceBand(74)).isEqualTo("Developing");
        assertThat(scoringService.performanceBand(50)).isEqualTo("Developing");
        assertThat(scoringService.performanceBand(49)).isEqualTo("Needs review");
        assertThat(scoringService.performanceBand(0)).isEqualTo("Needs review");
    }
}
