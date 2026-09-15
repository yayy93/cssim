package com.cssim.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cssim.model.Difficulty;
import com.cssim.model.Scenario;
import com.cssim.service.LabService;
import com.cssim.service.ScoringService;
import com.cssim.web.dto.AnswerCheckDto;
import com.cssim.web.dto.AnswerCheckRequest;
import com.cssim.web.dto.ScenarioDto;

import jakarta.validation.Valid;

/**
 * Scenario access for clients that are not working through a single lab attempt, such as
 * the Unity escape-room game, which draws a pool per difficulty and revisits questions.
 */
@RestController
@RequestMapping("/api/scenarios")
public class ScenarioController {

    private final LabService labService;

    private final ScoringService scoringService;

    public ScenarioController(LabService labService, ScoringService scoringService) {
        this.labService = labService;
        this.scoringService = scoringService;
    }

    /**
     * All scenarios belonging to labs of the given difficulty, or every scenario when no
     * difficulty is given. The answer key is stripped, as it is for the lab endpoints.
     */
    @GetMapping
    public List<ScenarioDto> pool(@RequestParam(required = false) Difficulty difficulty) {
        return labService.scenariosByDifficulty(difficulty).stream().map(ScenarioDto::from).toList();
    }

    /**
     * Grades one answer without recording it. Used where the same scenario can come round
     * again, which {@code POST /api/attempts/{id}/responses} refuses by design.
     */
    @PostMapping("/{id}/answer")
    public AnswerCheckDto check(@PathVariable String id, @Valid @RequestBody AnswerCheckRequest request) {
        Scenario scenario = labService.requireScenario(id);
        ScoringService.Grade grade = scoringService.grade(scenario, request.selectedOptionId());
        return new AnswerCheckDto(grade.correct(), grade.correctOptionId(), grade.explanation(),
                grade.pointsAwarded());
    }
}
