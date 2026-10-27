package com.cssim.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.cssim.model.Attempt;
import com.cssim.model.AttemptStatus;
import com.cssim.model.User;
import com.cssim.repository.AttemptRepository;
import com.cssim.web.dto.AttemptDto;
import com.cssim.web.dto.LabDto;
import com.cssim.web.dto.LabProgressDto;
import com.cssim.web.dto.ProgressDto;
import com.cssim.web.dto.TopicProgressDto;

/** FR-11: rolls a user's attempt history up into the dashboard view. */
@Service
public class ProgressService {

    private static final int RECENT_ATTEMPT_LIMIT = 10;

    private final AttemptRepository attemptRepository;

    private final UserService userService;

    private final ScoringService scoringService;

    private final LabService labService;

    public ProgressService(AttemptRepository attemptRepository, UserService userService,
            ScoringService scoringService, LabService labService) {
        this.attemptRepository = attemptRepository;
        this.userService = userService;
        this.scoringService = scoringService;
        this.labService = labService;
    }

    public ProgressDto progressFor(String userId) {
        User user = userService.requireById(userId);
        List<Attempt> attempts = attemptRepository.findByUserIdOrderByStartTimeDesc(userId);
        List<Attempt> completed = attempts.stream()
                .filter(a -> a.getStatus() == AttemptStatus.COMPLETED)
                .toList();

        // Best completed attempt per lab: repeating a lab should show improvement, not dilute it.
        Map<String, LabProgressDto> bestByLab = new LinkedHashMap<>();
        for (Attempt attempt : completed) {
            LabProgressDto existing = bestByLab.get(attempt.getLabId());
            int attemptsSoFar = existing == null ? 1 : existing.attempts() + 1;
            int bestScore = existing == null ? attempt.getScore() : Math.max(existing.bestScore(), attempt.getScore());
            int maxScore = Math.max(attempt.getMaxScore(), existing == null ? 0 : existing.maxScore());
            var lastCompleted = existing == null || existing.lastCompletedAt() == null
                    || (attempt.getCompletionTime() != null
                            && attempt.getCompletionTime().isAfter(existing.lastCompletedAt()))
                                    ? attempt.getCompletionTime()
                                    : existing.lastCompletedAt();

            bestByLab.put(attempt.getLabId(), new LabProgressDto(
                    attempt.getLabId(),
                    attempt.getLabTitle(),
                    attemptsSoFar,
                    bestScore,
                    maxScore,
                    scoringService.percentage(bestScore, maxScore),
                    lastCompleted));
        }

        List<LabProgressDto> labProgress = new ArrayList<>(bestByLab.values());
        labProgress.sort(Comparator.comparing(LabProgressDto::labTitle, Comparator.nullsLast(String::compareTo)));

        int totalScore = labProgress.stream().mapToInt(LabProgressDto::bestScore).sum();
        int totalPossible = labProgress.stream().mapToInt(LabProgressDto::maxScore).sum();
        int average = scoringService.percentage(totalScore, totalPossible);

        List<AttemptDto> recent = attempts.stream()
                .limit(RECENT_ATTEMPT_LIMIT)
                .map(AttemptDto::from)
                .toList();

        return new ProgressDto(
                user.getId(),
                user.getUsername(),
                attempts.size(),
                completed.size(),
                labProgress.size(),
                totalScore,
                totalPossible,
                average,
                scoringService.performanceBand(average),
                labProgress,
                topicProgress(bestByLab),
                recent);
    }

    /**
     * Rolls lab results up into subjects.
     *
     * <p>Every topic in the catalogue appears, whether or not it has been attempted, because
     * a subject someone has never touched is a weak spot too — arguably the most important
     * kind. Scores are summed rather than averaged, so a topic taught by two labs is not
     * flattered by doing well in only one of them.
     */
    private List<TopicProgressDto> topicProgress(Map<String, LabProgressDto> bestByLab) {
        record Tally(int labs, int attempts, int score, int max) {
        }

        Map<String, Tally> byTopic = new LinkedHashMap<>();
        for (LabDto lab : labService.listLabs()) {
            String topic = lab.topic() == null || lab.topic().isBlank() ? lab.category() : lab.topic();
            if (topic == null || topic.isBlank()) {
                continue;
            }
            LabProgressDto done = bestByLab.get(lab.id());
            Tally running = byTopic.getOrDefault(topic, new Tally(0, 0, 0, 0));
            byTopic.put(topic, new Tally(
                    running.labs() + 1,
                    running.attempts() + (done == null ? 0 : done.attempts()),
                    running.score() + (done == null ? 0 : done.bestScore()),
                    running.max() + (done == null ? 0 : done.maxScore())));
        }

        List<TopicProgressDto> topics = new ArrayList<>();
        byTopic.forEach((topic, tally) -> {
            int percentage = scoringService.percentage(tally.score(), tally.max());
            topics.add(new TopicProgressDto(topic, tally.labs(), tally.attempts(), tally.score(),
                    tally.max(), percentage,
                    tally.attempts() == 0 ? "Not started" : scoringService.performanceBand(percentage)));
        });
        // Weakest first: this list exists to show someone where to go next.
        topics.sort(Comparator.comparingInt(TopicProgressDto::percentage)
                .thenComparing(TopicProgressDto::topic));
        return topics;
    }
}
