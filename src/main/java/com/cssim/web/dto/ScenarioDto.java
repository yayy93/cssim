package com.cssim.web.dto;

import java.util.List;

import com.cssim.model.Difficulty;
import com.cssim.model.Scenario;
import com.cssim.model.ScenarioType;

/**
 * The student-facing view of a scenario. Which option is correct and the explanation are
 * withheld until an answer is submitted, so the answer key never reaches the browser early.
 */
public record ScenarioDto(
        String id,
        String labId,
        int orderIndex,
        ScenarioType type,
        String title,
        String scenarioText,
        List<EvidenceDto> evidence,
        int points,
        Difficulty difficulty,
        List<OptionDto> options) {

    public static ScenarioDto from(Scenario scenario) {
        return new ScenarioDto(
                scenario.getId(),
                scenario.getLabId(),
                scenario.getOrderIndex(),
                scenario.getType(),
                scenario.getTitle(),
                scenario.getScenarioText(),
                scenario.getEvidence().stream().map(EvidenceDto::from).toList(),
                scenario.getPoints(),
                scenario.getDifficulty(),
                scenario.getOptions().stream().map(OptionDto::from).toList());
    }
}
