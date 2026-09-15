package com.cssim.web.dto;

import java.util.List;

import com.cssim.model.ScenarioType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/** Administrator payload for creating or editing a scenario (FR-12). */
public record ScenarioRequest(
        int orderIndex,
        @NotNull ScenarioType type,
        @NotBlank String title,
        @NotBlank String scenarioText,
        List<@Valid EvidenceDto> evidence,
        @NotBlank String explanation,
        @Min(1) int points,
        @NotEmpty List<@Valid AnswerOptionRequest> options) {
}
