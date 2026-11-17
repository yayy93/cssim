package com.cssim.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.cssim.exception.BadRequestException;
import com.cssim.exception.ForbiddenException;
import com.cssim.exception.NotFoundException;
import com.cssim.model.AnswerOption;
import com.cssim.model.Attempt;
import com.cssim.model.AttemptStatus;
import com.cssim.model.Difficulty;
import com.cssim.model.Lab;
import com.cssim.model.Role;
import com.cssim.model.Scenario;
import com.cssim.model.UserResponse;
import com.cssim.repository.AttemptRepository;
import com.cssim.web.dto.AttemptDto;
import com.cssim.web.dto.AttemptResultDto;
import com.cssim.web.dto.FeedbackDto;
import com.cssim.web.dto.ReviewItemDto;

/**
 * Drives one run through a lab: starting it, grading each answer, and closing it out.
 */
@Service
public class AttemptService {

    private final AttemptRepository attemptRepository;

    private final LabService labService;

    private final ScoringService scoringService;

    public AttemptService(AttemptRepository attemptRepository, LabService labService,
            ScoringService scoringService) {
        this.attemptRepository = attemptRepository;
        this.labService = labService;
        this.scoringService = scoringService;
    }

    /**
     * FR-4. Starting a lab the user already has open resumes that attempt rather than
     * creating a second one, which is what makes the "exit and come back" flow work.
     */
    public Attempt start(String userId, String labId) {
        Lab lab = labService.requireLab(labId);
        List<Scenario> scenarios = labService.scenariosFor(labId);
        if (scenarios.isEmpty()) {
            throw new BadRequestException("This lab has no scenarios yet.");
        }

        Optional<Attempt> open = attemptRepository.findFirstByUserIdAndLabIdAndStatus(
                userId, labId, AttemptStatus.IN_PROGRESS);
        if (open.isEmpty()) {
            return attemptRepository.save(
                    new Attempt(userId, lab, scoringService.maxScore(scenarios), scenarios.size()));
        }

        Attempt attempt = open.get();
        // A lesson can gain questions after someone has already started it. Stretch the open
        // attempt to the current list. Answers already stored stay; a finished attempt is
        // never reopened or rewritten.
        if (extendToCurrentLesson(attempt, scenarios)) {
            attemptRepository.save(attempt);
        }
        return attempt;
    }

    /**
     * Counts and totals for the player. In-progress attempts report the lesson as it is now,
     * so a run that started at five questions does not offer results before the questions
     * added later have been answered. Completed attempts keep the length they finished at.
     */
    public AttemptDto viewForPlay(Attempt attempt) {
        if (attempt.getStatus() == AttemptStatus.COMPLETED) {
            return AttemptDto.from(attempt);
        }
        List<Scenario> current = labService.scenariosFor(attempt.getLabId());
        if (current.isEmpty()) {
            return AttemptDto.from(attempt);
        }
        return new AttemptDto(
                attempt.getId(),
                attempt.getLabId(),
                attempt.getLabTitle(),
                attempt.getStatus(),
                attempt.getScore(),
                attempt.getMaxScore(),
                current.size(),
                countAnswered(attempt, current),
                attempt.getStartTime(),
                attempt.getCompletionTime());
    }

    /**
     * Raises a stored lesson length when the lab has grown. Does nothing when the attempt is
     * already finished, or when the current list is the same length or shorter.
     *
     * @return true when the stored length or points total changed
     */
    private boolean extendToCurrentLesson(Attempt attempt, List<Scenario> current) {
        if (attempt.getStatus() == AttemptStatus.COMPLETED || current.size() <= attempt.getTotalScenarios()) {
            return false;
        }
        attempt.setTotalScenarios(current.size());
        attempt.setMaxScore(scoringService.maxScore(current));
        return true;
    }

    /** How many of the lab's current scenarios already have an answer. Removed questions do not count. */
    private int countAnswered(Attempt attempt, List<Scenario> current) {
        if (current.isEmpty()) {
            return attempt.getResponses().size();
        }
        Set<String> ids = current.stream().map(Scenario::getId).collect(Collectors.toSet());
        return (int) attempt.getResponses().stream()
                .map(UserResponse::getScenarioId)
                .filter(ids::contains)
                .distinct()
                .count();
    }

    /** FR-6 through FR-9: grade one answer, store it, and hand back the feedback. */
    public FeedbackDto submitResponse(String attemptId, String userId, String scenarioId, String selectedOptionId) {
        Attempt attempt = requireOwnedAttempt(attemptId, userId, Role.USER);

        if (attempt.getStatus() == AttemptStatus.COMPLETED) {
            throw new BadRequestException("This attempt is already complete.");
        }
        if (attempt.hasAnswered(scenarioId)) {
            throw new BadRequestException("You have already answered this scenario.");
        }

        Scenario scenario = labService.requireScenario(scenarioId);
        if (!scenario.getLabId().equals(attempt.getLabId())) {
            throw new BadRequestException("That scenario is not part of this lab.");
        }

        ScoringService.Grade grade = scoringService.grade(scenario, selectedOptionId);

        attempt.getResponses().add(new UserResponse(scenarioId, selectedOptionId, grade.correct(),
                grade.pointsAwarded()));
        attempt.setScore(scoringService.totalScore(attempt.getResponses()));
        // Move the learner before the next question is asked for.
        attempt.adjustLevel(grade.correct());

        List<Scenario> current = labService.scenariosFor(attempt.getLabId());
        extendToCurrentLesson(attempt, current);
        attemptRepository.save(attempt);

        int total = current.isEmpty() ? attempt.getTotalScenarios() : current.size();
        int answered = countAnswered(attempt, current);
        return new FeedbackDto(
                grade.correct(),
                grade.pointsAwarded(),
                grade.correctOptionId(),
                grade.explanation(),
                attempt.getScore(),
                answered,
                total,
                total > 0 && answered >= total);
    }

    /**
     * The next question to put in front of this learner, chosen by how they are doing.
     *
     * <p>Prefers an unanswered scenario at the attempt's current level. When that level is
     * exhausted it widens outwards to the nearest level that still has something left,
     * rather than ending the lab early: every scenario is still asked exactly once, so the
     * score remains comparable between learners. What adapts is the <em>order</em>, which
     * is what decides whether a lab feels like a slope or a wall.
     *
     * @return the chosen scenario, or empty when every scenario has been answered
     */
    public Optional<Scenario> nextScenario(String attemptId, String userId) {
        Attempt attempt = requireOwnedAttempt(attemptId, userId, Role.USER);
        if (attempt.getStatus() == AttemptStatus.COMPLETED) {
            return Optional.empty();
        }

        List<Scenario> remaining = labService.scenariosFor(attempt.getLabId()).stream()
                .filter(scenario -> !attempt.hasAnswered(scenario.getId()))
                .toList();
        if (remaining.isEmpty()) {
            return Optional.empty();
        }

        Difficulty target = attempt.getCurrentLevel() == null
                ? Difficulty.BEGINNER
                : attempt.getCurrentLevel();

        // Closest level first, then earliest in the authored order so the choice is
        // deterministic and a given run can be reproduced when debugging.
        return remaining.stream()
                .min(Comparator
                        .comparingInt((Scenario scenario) -> distance(scenario.getDifficulty(), target))
                        .thenComparingInt(Scenario::getOrderIndex));
    }

    private static int distance(Difficulty actual, Difficulty target) {
        Difficulty left = actual == null ? Difficulty.BEGINNER : actual;
        return Math.abs(left.ordinal() - target.ordinal());
    }

    /** FR-9 and FR-10: close the attempt and persist the final score. */
    public AttemptResultDto complete(String attemptId, String userId) {
        Attempt attempt = requireOwnedAttempt(attemptId, userId, Role.USER);

        if (attempt.getStatus() != AttemptStatus.COMPLETED) {
            attempt.setScore(scoringService.totalScore(attempt.getResponses()));
            attempt.setStatus(AttemptStatus.COMPLETED);
            attempt.setCompletionTime(Instant.now());
            attemptRepository.save(attempt);
        }

        return buildResult(attempt);
    }

    public Attempt requireOwnedAttempt(String attemptId, String userId, Role callerRole) {
        Attempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new NotFoundException("Attempt not found: " + attemptId));

        if (callerRole != Role.ADMIN && !attempt.getUserId().equals(userId)) {
            throw new ForbiddenException("This attempt belongs to another user.");
        }
        return attempt;
    }

    /** Builds the end-of-lab summary, pairing each answer with its scenario for review. */
    public AttemptResultDto buildResult(Attempt attempt) {
        Map<String, Scenario> scenariosById = labService.scenariosFor(attempt.getLabId()).stream()
                .collect(Collectors.toMap(Scenario::getId, Function.identity(), (a, b) -> a, LinkedHashMap::new));

        List<ReviewItemDto> review = new ArrayList<>();
        for (UserResponse response : attempt.getResponses()) {
            Scenario scenario = scenariosById.get(response.getScenarioId());
            if (scenario == null) {
                // The scenario was removed by an administrator after the attempt was taken.
                review.add(new ReviewItemDto(response.getScenarioId(), "(scenario removed)", null, null,
                        response.isCorrect(), response.getPointsAwarded(), null));
                continue;
            }
            review.add(new ReviewItemDto(
                    scenario.getId(),
                    scenario.getTitle(),
                    optionText(scenario, response.getSelectedOptionId()),
                    optionText(scenario, correctOptionId(scenario)),
                    response.isCorrect(),
                    response.getPointsAwarded(),
                    scenario.getExplanation()));
        }

        int percentage = scoringService.percentage(attempt.getScore(), attempt.getMaxScore());
        return new AttemptResultDto(
                attempt.getId(),
                attempt.getLabId(),
                attempt.getLabTitle(),
                attempt.getScore(),
                attempt.getMaxScore(),
                percentage,
                scoringService.performanceBand(percentage),
                attempt.correctCount(),
                attempt.getTotalScenarios(),
                attempt.getCompletionTime(),
                review);
    }

    private String correctOptionId(Scenario scenario) {
        AnswerOption correct = scenario.correctOption();
        return correct == null ? null : correct.getId();
    }

    private String optionText(Scenario scenario, String optionId) {
        if (optionId == null) {
            return null;
        }
        return scenario.getOptions().stream()
                .filter(o -> o.getId().equals(optionId))
                .map(AnswerOption::getText)
                .findFirst()
                .orElse(null);
    }
}
