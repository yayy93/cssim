package com.cssim.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.cssim.model.Attempt;
import com.cssim.model.AttemptStatus;
import com.cssim.model.Lab;
import com.cssim.model.Role;
import com.cssim.model.User;
import com.cssim.repository.AttemptRepository;
import com.cssim.web.dto.ProgressDto;

@ExtendWith(MockitoExtension.class)
class ProgressServiceTest {

    private static final String USER_ID = "user-1";

    @Mock
    private AttemptRepository attemptRepository;

    @Mock
    private UserService userService;

    @Mock
    private LabService labService;

    private ProgressService progressService;

    @BeforeEach
    void setUp() {
        progressService = new ProgressService(attemptRepository, userService, new ScoringService(),
                labService);

        User user = new User("student", "student@cssim.local", "hash", Role.USER);
        user.setId(USER_ID);
        when(userService.requireById(USER_ID)).thenReturn(user);
    }

    private Attempt attempt(String labId, String title, int score, AttemptStatus status, String completedAt) {
        Lab lab = new Lab(title, "desc", null, "cat", 1);
        lab.setId(labId);
        Attempt attempt = new Attempt(USER_ID, lab, 50, 5);
        attempt.setScore(score);
        attempt.setStatus(status);
        if (completedAt != null) {
            attempt.setCompletionTime(Instant.parse(completedAt));
        }
        return attempt;
    }

    @Test
    void summarisesAnEmptyHistory() {
        when(attemptRepository.findByUserIdOrderByStartTimeDesc(USER_ID)).thenReturn(List.of());

        ProgressDto progress = progressService.progressFor(USER_ID);

        assertThat(progress.username()).isEqualTo("student");
        assertThat(progress.totalAttempts()).isZero();
        assertThat(progress.labsCompleted()).isZero();
        assertThat(progress.averagePercentage()).isZero();
        assertThat(progress.labProgress()).isEmpty();
    }

    @Test
    void countsOnlyCompletedAttemptsTowardsLabProgress() {
        when(attemptRepository.findByUserIdOrderByStartTimeDesc(USER_ID)).thenReturn(List.of(
                attempt("lab-1", "Phishing", 40, AttemptStatus.COMPLETED, "2026-02-01T10:00:00Z"),
                attempt("lab-2", "Passwords", 0, AttemptStatus.IN_PROGRESS, null)));

        ProgressDto progress = progressService.progressFor(USER_ID);

        assertThat(progress.totalAttempts()).isEqualTo(2);
        assertThat(progress.completedAttempts()).isEqualTo(1);
        assertThat(progress.labsCompleted()).isEqualTo(1);
        assertThat(progress.labProgress()).hasSize(1);
        assertThat(progress.averagePercentage()).isEqualTo(80);
    }

    @Test
    void keepsTheBestScorePerLabWhenALabIsRepeated() {
        when(attemptRepository.findByUserIdOrderByStartTimeDesc(USER_ID)).thenReturn(List.of(
                attempt("lab-1", "Phishing", 20, AttemptStatus.COMPLETED, "2026-02-03T10:00:00Z"),
                attempt("lab-1", "Phishing", 45, AttemptStatus.COMPLETED, "2026-02-02T10:00:00Z"),
                attempt("lab-1", "Phishing", 30, AttemptStatus.COMPLETED, "2026-02-01T10:00:00Z")));

        ProgressDto progress = progressService.progressFor(USER_ID);

        assertThat(progress.labProgress()).hasSize(1);
        assertThat(progress.labProgress().get(0).attempts()).isEqualTo(3);
        assertThat(progress.labProgress().get(0).bestScore()).isEqualTo(45);
        assertThat(progress.labProgress().get(0).bestPercentage()).isEqualTo(90);
        // The most recent completion time wins, not merely the last one seen.
        assertThat(progress.labProgress().get(0).lastCompletedAt()).isEqualTo(Instant.parse("2026-02-03T10:00:00Z"));
        assertThat(progress.totalScore()).isEqualTo(45);
        assertThat(progress.performanceBand()).isEqualTo("Excellent");
    }

    @Test
    void averagesAcrossTheBestScoreOfEachLab() {
        when(attemptRepository.findByUserIdOrderByStartTimeDesc(USER_ID)).thenReturn(List.of(
                attempt("lab-1", "Phishing", 50, AttemptStatus.COMPLETED, "2026-02-01T10:00:00Z"),
                attempt("lab-2", "URLs", 25, AttemptStatus.COMPLETED, "2026-02-02T10:00:00Z")));

        ProgressDto progress = progressService.progressFor(USER_ID);

        assertThat(progress.totalScore()).isEqualTo(75);
        assertThat(progress.totalPossible()).isEqualTo(100);
        assertThat(progress.averagePercentage()).isEqualTo(75);
        assertThat(progress.performanceBand()).isEqualTo("Proficient");
    }

    @Test
    void limitsRecentAttemptsToTen() {
        List<Attempt> many = java.util.stream.IntStream.range(0, 14)
                .mapToObj(i -> attempt("lab-" + i, "Lab " + i, 10, AttemptStatus.COMPLETED, "2026-02-01T10:00:00Z"))
                .toList();
        when(attemptRepository.findByUserIdOrderByStartTimeDesc(USER_ID)).thenReturn(many);

        ProgressDto progress = progressService.progressFor(USER_ID);

        assertThat(progress.totalAttempts()).isEqualTo(14);
        assertThat(progress.recentAttempts()).hasSize(10);
    }
}
