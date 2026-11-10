package com.cssim.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.cssim.exception.BadRequestException;
import com.cssim.exception.ForbiddenException;
import com.cssim.exception.NotFoundException;
import com.cssim.model.AnswerOption;
import com.cssim.model.Attempt;
import com.cssim.model.AttemptStatus;
import com.cssim.model.Lab;
import com.cssim.model.Role;
import com.cssim.model.Scenario;
import com.cssim.model.UserResponse;
import com.cssim.repository.AttemptRepository;
import com.cssim.web.dto.AttemptDto;
import com.cssim.web.dto.AttemptResultDto;
import com.cssim.web.dto.FeedbackDto;

@ExtendWith(MockitoExtension.class)
class AttemptServiceTest {

    private static final String USER_ID = "user-1";

    private static final String LAB_ID = "lab-1";

    @Mock
    private AttemptRepository attemptRepository;

    @Mock
    private LabService labService;

    private AttemptService attemptService;

    private Lab lab;

    private Scenario scenarioOne;

    private Scenario scenarioTwo;

    @BeforeEach
    void setUp() {
        attemptService = new AttemptService(attemptRepository, labService, new ScoringService());

        lab = new Lab("Phishing Email Identification", "desc", null, "Email Security", 1);
        lab.setId(LAB_ID);

        scenarioOne = scenario("sc-1", 1, 10);
        scenarioTwo = scenario("sc-2", 2, 10);
    }

    private Scenario scenario(String id, int order, int points) {
        Scenario scenario = new Scenario();
        scenario.setId(id);
        scenario.setLabId(LAB_ID);
        scenario.setOrderIndex(order);
        scenario.setTitle("Scenario " + order);
        scenario.setPoints(points);
        scenario.setExplanation("Explanation " + order);
        scenario.setOptions(List.of(
                new AnswerOption("phishing", "Phishing", true),
                new AnswerOption("legitimate", "Legitimate", false)));
        return scenario;
    }

    private Attempt inProgressAttempt() {
        Attempt attempt = new Attempt(USER_ID, lab, 20, 2);
        attempt.setId("attempt-1");
        return attempt;
    }

    // ------------------------------------------------------------------ start

    @Test
    void startCreatesAnAttemptWhenNoneIsOpen() {
        when(labService.requireLab(LAB_ID)).thenReturn(lab);
        when(labService.scenariosFor(LAB_ID)).thenReturn(List.of(scenarioOne, scenarioTwo));
        when(attemptRepository.findFirstByUserIdAndLabIdAndStatus(USER_ID, LAB_ID, AttemptStatus.IN_PROGRESS))
                .thenReturn(Optional.empty());
        when(attemptRepository.save(any(Attempt.class))).thenAnswer(call -> call.getArgument(0));

        Attempt attempt = attemptService.start(USER_ID, LAB_ID);

        assertThat(attempt.getUserId()).isEqualTo(USER_ID);
        assertThat(attempt.getLabTitle()).isEqualTo("Phishing Email Identification");
        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.IN_PROGRESS);
        assertThat(attempt.getMaxScore()).isEqualTo(20);
        assertThat(attempt.getTotalScenarios()).isEqualTo(2);
    }

    @Test
    void startResumesAnOpenAttemptInsteadOfCreatingASecond() {
        Attempt existing = inProgressAttempt();
        existing.getResponses().add(new UserResponse("sc-1", "phishing", true, 10));

        when(labService.requireLab(LAB_ID)).thenReturn(lab);
        when(labService.scenariosFor(LAB_ID)).thenReturn(List.of(scenarioOne, scenarioTwo));
        when(attemptRepository.findFirstByUserIdAndLabIdAndStatus(USER_ID, LAB_ID, AttemptStatus.IN_PROGRESS))
                .thenReturn(Optional.of(existing));

        Attempt attempt = attemptService.start(USER_ID, LAB_ID);

        assertThat(attempt).isSameAs(existing);
        assertThat(attempt.getResponses()).hasSize(1);
        verify(attemptRepository, never()).save(any());
    }

    @Test
    void resumingExtendsAShortLessonWithoutDroppingAnswersOrFinishingIt() {
        Attempt existing = inProgressAttempt();
        existing.getResponses().add(new UserResponse("sc-1", "phishing", true, 10));
        existing.getResponses().add(new UserResponse("sc-removed", "phishing", true, 10));
        Scenario scenarioThree = scenario("sc-3", 3, 10);

        when(labService.requireLab(LAB_ID)).thenReturn(lab);
        when(labService.scenariosFor(LAB_ID)).thenReturn(List.of(scenarioOne, scenarioTwo, scenarioThree));
        when(attemptRepository.findFirstByUserIdAndLabIdAndStatus(USER_ID, LAB_ID, AttemptStatus.IN_PROGRESS))
                .thenReturn(Optional.of(existing));
        when(attemptRepository.save(any(Attempt.class))).thenAnswer(call -> call.getArgument(0));

        Attempt attempt = attemptService.start(USER_ID, LAB_ID);

        assertThat(attempt).isSameAs(existing);
        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.IN_PROGRESS);
        assertThat(attempt.getTotalScenarios()).isEqualTo(3);
        assertThat(attempt.getMaxScore()).isEqualTo(30);
        assertThat(attempt.getResponses()).extracting(UserResponse::getScenarioId)
                .containsExactly("sc-1", "sc-removed");

        AttemptDto view = attemptService.viewForPlay(attempt);
        // The removed question stays stored, but it does not count toward the current lesson.
        assertThat(view.totalScenarios()).isEqualTo(3);
        assertThat(view.answeredCount()).isEqualTo(1);
        assertThat(view.status()).isEqualTo(AttemptStatus.IN_PROGRESS);
    }

    @Test
    void feedbackWaitsUntilEveryCurrentScenarioIsAnswered() {
        Attempt attempt = inProgressAttempt();
        attempt.getResponses().add(new UserResponse("sc-1", "phishing", true, 10));
        Scenario scenarioThree = scenario("sc-3", 3, 10);

        when(attemptRepository.findById("attempt-1")).thenReturn(Optional.of(attempt));
        when(labService.requireScenario("sc-2")).thenReturn(scenarioTwo);
        when(labService.scenariosFor(LAB_ID)).thenReturn(List.of(scenarioOne, scenarioTwo, scenarioThree));

        FeedbackDto feedback = attemptService.submitResponse("attempt-1", USER_ID, "sc-2", "phishing");

        assertThat(feedback.answeredCount()).isEqualTo(2);
        assertThat(feedback.totalScenarios()).isEqualTo(3);
        assertThat(feedback.allScenariosAnswered()).isFalse();
        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.IN_PROGRESS);
        assertThat(attempt.getTotalScenarios()).isEqualTo(3);
        assertThat(attempt.getResponses()).hasSize(2);
    }

    @Test
    void aFinishedAttemptKeepsTheLengthItWasCompletedAt() {
        Attempt attempt = inProgressAttempt();
        attempt.setStatus(AttemptStatus.COMPLETED);
        attempt.setScore(20);
        attempt.setCompletionTime(java.time.Instant.parse("2026-01-01T00:00:00Z"));
        Scenario scenarioThree = scenario("sc-3", 3, 10);

        when(attemptRepository.findById("attempt-1")).thenReturn(Optional.of(attempt));
        when(labService.scenariosFor(LAB_ID)).thenReturn(List.of(scenarioOne, scenarioTwo, scenarioThree));

        AttemptResultDto result = attemptService.complete("attempt-1", USER_ID);

        verify(attemptRepository, never()).save(any());
        assertThat(attempt.getTotalScenarios()).isEqualTo(2);
        assertThat(attempt.getMaxScore()).isEqualTo(20);
        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.COMPLETED);
        assertThat(result.totalScenarios()).isEqualTo(2);

        AttemptDto view = attemptService.viewForPlay(attempt);
        assertThat(view.totalScenarios()).isEqualTo(2);
        assertThat(view.answeredCount()).isZero();
    }

    @Test
    void startRejectsALabWithNoScenarios() {
        when(labService.requireLab(LAB_ID)).thenReturn(lab);
        when(labService.scenariosFor(LAB_ID)).thenReturn(List.of());

        assertThatThrownBy(() -> attemptService.start(USER_ID, LAB_ID))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("no scenarios");
    }

    // ------------------------------------------------------------------ answering

    @Test
    void submittingACorrectAnswerScoresAndStoresIt() {
        Attempt attempt = inProgressAttempt();
        when(attemptRepository.findById("attempt-1")).thenReturn(Optional.of(attempt));
        when(labService.requireScenario("sc-1")).thenReturn(scenarioOne);

        FeedbackDto feedback = attemptService.submitResponse("attempt-1", USER_ID, "sc-1", "phishing");

        assertThat(feedback.correct()).isTrue();
        assertThat(feedback.pointsAwarded()).isEqualTo(10);
        assertThat(feedback.runningScore()).isEqualTo(10);
        assertThat(feedback.answeredCount()).isEqualTo(1);
        assertThat(feedback.totalScenarios()).isEqualTo(2);
        assertThat(feedback.allScenariosAnswered()).isFalse();
        assertThat(feedback.explanation()).isEqualTo("Explanation 1");

        ArgumentCaptor<Attempt> saved = ArgumentCaptor.forClass(Attempt.class);
        verify(attemptRepository).save(saved.capture());
        assertThat(saved.getValue().getScore()).isEqualTo(10);
        assertThat(saved.getValue().getResponses()).hasSize(1);
    }

    @Test
    void submittingAWrongAnswerScoresZeroButIsStillRecorded() {
        Attempt attempt = inProgressAttempt();
        when(attemptRepository.findById("attempt-1")).thenReturn(Optional.of(attempt));
        when(labService.requireScenario("sc-1")).thenReturn(scenarioOne);

        FeedbackDto feedback = attemptService.submitResponse("attempt-1", USER_ID, "sc-1", "legitimate");

        assertThat(feedback.correct()).isFalse();
        assertThat(feedback.pointsAwarded()).isZero();
        assertThat(feedback.runningScore()).isZero();
        assertThat(attempt.getResponses()).hasSize(1);
    }

    @Test
    void reportsWhenTheFinalScenarioHasBeenAnswered() {
        Attempt attempt = inProgressAttempt();
        attempt.getResponses().add(new UserResponse("sc-1", "phishing", true, 10));
        when(attemptRepository.findById("attempt-1")).thenReturn(Optional.of(attempt));
        when(labService.requireScenario("sc-2")).thenReturn(scenarioTwo);

        FeedbackDto feedback = attemptService.submitResponse("attempt-1", USER_ID, "sc-2", "phishing");

        assertThat(feedback.allScenariosAnswered()).isTrue();
        assertThat(feedback.runningScore()).isEqualTo(20);
    }

    @Test
    void rejectsASecondAnswerToTheSameScenario() {
        Attempt attempt = inProgressAttempt();
        attempt.getResponses().add(new UserResponse("sc-1", "legitimate", false, 0));
        when(attemptRepository.findById("attempt-1")).thenReturn(Optional.of(attempt));

        assertThatThrownBy(() -> attemptService.submitResponse("attempt-1", USER_ID, "sc-1", "phishing"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already answered");

        verify(attemptRepository, never()).save(any());
    }

    @Test
    void rejectsAScenarioFromADifferentLab() {
        Attempt attempt = inProgressAttempt();
        Scenario foreign = scenario("sc-9", 1, 10);
        foreign.setLabId("some-other-lab");

        when(attemptRepository.findById("attempt-1")).thenReturn(Optional.of(attempt));
        when(labService.requireScenario("sc-9")).thenReturn(foreign);

        assertThatThrownBy(() -> attemptService.submitResponse("attempt-1", USER_ID, "sc-9", "phishing"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not part of this lab");
    }

    @Test
    void rejectsAnswersOnACompletedAttempt() {
        Attempt attempt = inProgressAttempt();
        attempt.setStatus(AttemptStatus.COMPLETED);
        when(attemptRepository.findById("attempt-1")).thenReturn(Optional.of(attempt));

        assertThatThrownBy(() -> attemptService.submitResponse("attempt-1", USER_ID, "sc-1", "phishing"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already complete");
    }

    // ------------------------------------------------------------------ ownership

    @Test
    void refusesToLoadAnotherUsersAttempt() {
        when(attemptRepository.findById("attempt-1")).thenReturn(Optional.of(inProgressAttempt()));

        assertThatThrownBy(() -> attemptService.requireOwnedAttempt("attempt-1", "someone-else", Role.USER))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void allowsAnAdministratorToLoadAnyAttempt() {
        when(attemptRepository.findById("attempt-1")).thenReturn(Optional.of(inProgressAttempt()));

        Attempt attempt = attemptService.requireOwnedAttempt("attempt-1", "an-admin", Role.ADMIN);

        assertThat(attempt.getUserId()).isEqualTo(USER_ID);
    }

    @Test
    void reportsAMissingAttempt() {
        when(attemptRepository.findById("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> attemptService.requireOwnedAttempt("nope", USER_ID, Role.USER))
                .isInstanceOf(NotFoundException.class);
    }

    // ------------------------------------------------------------------ completing

    @Test
    void completingStoresTheFinalScoreAndBuildsTheReview() {
        Attempt attempt = inProgressAttempt();
        attempt.getResponses().add(new UserResponse("sc-1", "phishing", true, 10));
        attempt.getResponses().add(new UserResponse("sc-2", "legitimate", false, 0));

        when(attemptRepository.findById("attempt-1")).thenReturn(Optional.of(attempt));
        when(labService.scenariosFor(LAB_ID)).thenReturn(List.of(scenarioOne, scenarioTwo));

        AttemptResultDto result = attemptService.complete("attempt-1", USER_ID);

        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.COMPLETED);
        assertThat(attempt.getCompletionTime()).isNotNull();
        verify(attemptRepository).save(attempt);

        assertThat(result.score()).isEqualTo(10);
        assertThat(result.maxScore()).isEqualTo(20);
        assertThat(result.percentage()).isEqualTo(50);
        assertThat(result.performanceBand()).isEqualTo("Developing");
        assertThat(result.correctCount()).isEqualTo(1);
        assertThat(result.review()).hasSize(2);

        assertThat(result.review().get(1).correct()).isFalse();
        assertThat(result.review().get(1).selectedOptionText()).isEqualTo("Legitimate");
        assertThat(result.review().get(1).correctOptionText()).isEqualTo("Phishing");
        assertThat(result.review().get(1).explanation()).isEqualTo("Explanation 2");
    }

    @Test
    void completingAnAlreadyCompletedAttemptDoesNotRescoreIt() {
        Attempt attempt = inProgressAttempt();
        attempt.setStatus(AttemptStatus.COMPLETED);
        attempt.setScore(20);
        attempt.setCompletionTime(java.time.Instant.parse("2026-01-01T00:00:00Z"));

        when(attemptRepository.findById("attempt-1")).thenReturn(Optional.of(attempt));
        when(labService.scenariosFor(LAB_ID)).thenReturn(List.of(scenarioOne, scenarioTwo));

        AttemptResultDto result = attemptService.complete("attempt-1", USER_ID);

        verify(attemptRepository, never()).save(any());
        assertThat(result.score()).isEqualTo(20);
        assertThat(attempt.getCompletionTime()).isEqualTo(java.time.Instant.parse("2026-01-01T00:00:00Z"));
    }

    @Test
    void reviewSurvivesAScenarioThatWasDeletedAfterTheAttempt() {
        Attempt attempt = inProgressAttempt();
        attempt.getResponses().add(new UserResponse("sc-removed", "phishing", true, 10));

        when(attemptRepository.findById("attempt-1")).thenReturn(Optional.of(attempt));
        when(labService.scenariosFor(LAB_ID)).thenReturn(List.of(scenarioOne));

        AttemptResultDto result = attemptService.complete("attempt-1", USER_ID);

        assertThat(result.review()).hasSize(1);
        assertThat(result.review().get(0).title()).isEqualTo("(scenario removed)");
        assertThat(result.review().get(0).correct()).isTrue();
    }

    @Test
    void doesNotConsultTheLabServiceForAMissingAttempt() {
        when(attemptRepository.findById(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> attemptService.complete("gone", USER_ID)).isInstanceOf(NotFoundException.class);

        verify(labService, never()).scenariosFor(eq(LAB_ID));
    }
}
