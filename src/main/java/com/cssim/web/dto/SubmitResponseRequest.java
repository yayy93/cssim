package com.cssim.web.dto;

import jakarta.validation.constraints.NotBlank;

public record SubmitResponseRequest(@NotBlank String scenarioId, @NotBlank String selectedOptionId) {
}
