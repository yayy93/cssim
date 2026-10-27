package com.cssim.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.cssim.model.Attempt;
import com.cssim.model.Difficulty;
import com.cssim.model.Lab;
import com.cssim.model.Scenario;
import com.cssim.model.UserResponse;
import com.cssim.repository.AttemptRepository;

/**
 * Covers the adaptive half of a lab: which question comes next, and how the level moves
 * under it.
 */
@ExtendWith(MockitoExtension.class)
class AdaptiveSelectionTest {

    private static final String USER_ID = "user-1";

    private static final String LAB_ID = "lab-1";

    private static final String ATTEMPT_ID = "attempt-1";

    @Mock
    private AttemptRepository attemptRepository;

    @Mock
    private LabService labService;

    private AttemptService attemptService;

    private Attempt attempt;

    @BeforeEach
    void setUp() {
        attemptService = new AttemptService(attemptRepository, labService, new ScoringService());

        Lab lab = new Lab("Phishing", "desc", Difficulty.BEGINNER, "Email Security", "Phishing", 1);
        lab.setId(LAB_ID);

        attempt = new Attempt(USER_ID, lab, 50, 5);
        attempt.setId(ATTEMPT_ID);
    }

    private static Scenario scenario(String id, int order, Difficulty difficulty) {
        Scenario scenario = new Scenario();
        scenario.setId(id);
        scenario.setLabId(LAB_ID);
        scenario.setOrderIndex(order);
        scenario.setDifficulty(difficulty);
        return scenario;
    }

    private void catalogue(Scenario... scenarios) {
        when(attemptRepository.findById(ATTEMPT_ID)).thenReturn(Optional.of(attempt));
        when(labService.scenariosFor(LAB_ID)).thenReturn(List.of(scenarios));
    }

    @Test
    void startsAtTheLabsOwnLevel() {
        assertThat(attempt.getCurrentLevel()).isEqualTo(Difficulty.BEGINNER);
    }

    @Test
    void anAdvancedLabStartsAdvanced() {
        Lab hard = new Lab("Logs", "desc", Difficulty.ADVANCED, "Detection", "Log analysis", 6);
        hard.setId("lab-9");
        assertThat(new Attempt(USER_ID, hard, 50, 5).getCurrentLevel()).isEqualTo(Difficulty.ADVANCED);
    }

    @Test
    void movesUpOneStepWhenCorrect() {
        attempt.adjustLevel(true);
        assertThat(attempt.getCurrentLevel()).isEqualTo(Difficulty.INTERMEDIATE);
    }

    @Test
    void stopsAtTheTopOfTheScale() {
        attempt.adjustLevel(true);
        attempt.adjustLevel(true);
        attempt.adjustLevel(true);
        assertThat(attempt.getCurrentLevel()).isEqualTo(Difficulty.ADVANCED);
    }

    @Test
    void stopsAtTheBottomOfTheScale() {
        attempt.adjustLevel(false);
        attempt.adjustLevel(false);
        assertThat(attempt.getCurrentLevel()).isEqualTo(Difficulty.BEGINNER);
    }

    @Test
    void picksAScenarioAtTheCurrentLevel() {
        catalogue(
                scenario("easy", 1, Difficulty.BEGINNER),
                scenario("mid", 2, Difficulty.INTERMEDIATE),
                scenario("hard", 3, Difficulty.ADVANCED));
        attempt.setCurrentLevel(Difficulty.INTERMEDIATE);

        assertThat(attemptService.nextScenario(ATTEMPT_ID, USER_ID))
                .map(Scenario::getId)
                .contains("mid");
    }

    @Test
    void fallsBackToTheNearestLevelWhenTheCurrentOneIsExhausted() {
        catalogue(
                scenario("easy", 1, Difficulty.BEGINNER),
                scenario("hard", 3, Difficulty.ADVANCED));
        attempt.setCurrentLevel(Difficulty.INTERMEDIATE);
        // Both are one step away; the earlier of the two wins so the order is deterministic.
        assertThat(attemptService.nextScenario(ATTEMPT_ID, USER_ID))
                .map(Scenario::getId)
                .contains("easy");
    }

    @Test
    void neverRepeatsAnAnsweredScenario() {
        catalogue(
                scenario("easy", 1, Difficulty.BEGINNER),
                scenario("easy-two", 2, Difficulty.BEGINNER));
        attempt.getResponses().add(new UserResponse("easy", "a", true, 10));

        assertThat(attemptService.nextScenario(ATTEMPT_ID, USER_ID))
                .map(Scenario::getId)
                .contains("easy-two");
    }

    @Test
    void isEmptyOnceEveryScenarioHasBeenAnswered() {
        catalogue(scenario("only", 1, Difficulty.BEGINNER));
        attempt.getResponses().add(new UserResponse("only", "a", true, 10));

        assertThat(attemptService.nextScenario(ATTEMPT_ID, USER_ID)).isEmpty();
    }

    @Test
    void treatsAnUntaggedScenarioAsBeginner() {
        catalogue(
                scenario("untagged", 1, null),
                scenario("hard", 2, Difficulty.ADVANCED));
        attempt.setCurrentLevel(Difficulty.BEGINNER);

        assertThat(attemptService.nextScenario(ATTEMPT_ID, USER_ID))
                .map(Scenario::getId)
                .contains("untagged");
    }
}
