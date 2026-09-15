package com.cssim.web.dto;

import jakarta.validation.constraints.NotBlank;

public record AnswerCheckRequest(@NotBlank String selectedOptionId) {
}
