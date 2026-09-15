package com.cssim.web.dto;

import com.cssim.model.Difficulty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Administrator payload for creating or editing a lab (FR-12). */
public record LabRequest(
        @NotBlank String title,
        @NotBlank String description,
        @NotNull Difficulty difficulty,
        @NotBlank String category,
        int displayOrder) {
}
