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
import com.cssim.model.Difficulty;
import com.cssim.model.Lab;
import com.cssim.model.Role;
import com.cssim.model.User;
import com.cssim.repository.AttemptRepository;
import com.cssim.web.dto.LabDto;
import com.cssim.web.dto.ProgressDto;
import com.cssim.web.dto.TopicProgressDto;

/** Covers rolling lab results up into the per-topic view the progress screen shows. */
@ExtendWith(MockitoExtension.class)
class TopicProgressTest {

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
        progressService = new ProgressService(attemptRepository, userService, new ScoringService(), labService);

        User user = new User("student", "student@cssim.local", "hash", Role.USER);
        user.setId(USER_ID);
        when(userService.requireById(USER_ID)).thenReturn(user);
    }

    private static LabDto lab(String id, String title, String category, String topic) {
        return new LabDto(id, title, "desc", Difficulty.BEGINNER, category, topic, 1, 5, 50);
    }

    private Attempt completed(String labId, String title, int score) {
        Lab lab = new Lab(title, "desc", Difficulty.BEGINNER, "cat", 1);
        lab.setId(labId);
        Attempt attempt = new Attempt(USER_ID, lab, 50, 5);
        attempt.setScore(score);
        attempt.setStatus(AttemptStatus.COMPLETED);
        attempt.setCompletionTime(Instant.parse("2026-01-01T10:00:00Z"));
        return attempt;
    }

    private TopicProgressDto topic(ProgressDto progress, String name) {
        return progress.topicProgress().stream()
                .filter(t -> t.topic().equals(name))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no topic " + name));
    }

    @Test
    void reportsTopicsNobodyHasAttemptedYet() {
        when(labService.listLabs()).thenReturn(List.of(lab("lab-1", "Phishing", "Email", "Phishing")));
        when(attemptRepository.findByUserIdOrderByStartTimeDesc(USER_ID)).thenReturn(List.of());

        TopicProgressDto phishing = topic(progressService.progressFor(USER_ID), "Phishing");
        assertThat(phishing.attempts()).isZero();
        assertThat(phishing.percentage()).isZero();
        assertThat(phishing.band()).isEqualTo("Not started");
    }

    @Test
    void sumsTwoLabsThatTeachTheSameTopic() {
        when(labService.listLabs()).thenReturn(List.of(
                lab("lab-pw", "Password Security", "Identity and Access", "Identity"),
                lab("lab-mfa", "MFA Decisions", "Identity and Access", "Identity")));
        when(attemptRepository.findByUserIdOrderByStartTimeDesc(USER_ID)).thenReturn(List.of(
                completed("lab-pw", "Password Security", 50),
                completed("lab-mfa", "MFA Decisions", 0)));

        TopicProgressDto identity = topic(progressService.progressFor(USER_ID), "Identity");
        assertThat(identity.labCount()).isEqualTo(2);
        // 50 of a possible 100 across both labs: summed, not averaged to the better one.
        assertThat(identity.bestScore()).isEqualTo(50);
        assertThat(identity.maxScore()).isEqualTo(100);
        assertThat(identity.percentage()).isEqualTo(50);
    }

    @Test
    void ordersWeakestTopicFirst() {
        when(labService.listLabs()).thenReturn(List.of(
                lab("lab-a", "Strong", "Cat", "Strong topic"),
                lab("lab-b", "Weak", "Cat", "Weak topic")));
        when(attemptRepository.findByUserIdOrderByStartTimeDesc(USER_ID)).thenReturn(List.of(
                completed("lab-a", "Strong", 50),
                completed("lab-b", "Weak", 10)));

        assertThat(progressService.progressFor(USER_ID).topicProgress())
                .extracting(TopicProgressDto::topic)
                .containsExactly("Weak topic", "Strong topic");
    }

    @Test
    void fallsBackToCategoryWhenALabHasNoTopic() {
        when(labService.listLabs()).thenReturn(List.of(lab("lab-1", "Legacy", "Email Security", null)));
        when(attemptRepository.findByUserIdOrderByStartTimeDesc(USER_ID)).thenReturn(List.of());

        assertThat(progressService.progressFor(USER_ID).topicProgress())
                .extracting(TopicProgressDto::topic)
                .containsExactly("Email Security");
    }
}
