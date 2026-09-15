package com.cssim.web.dto;

import jakarta.validation.constraints.NotBlank;

public record AnswerOptionRequest(String id, @NotBlank String text, boolean correct) {
}
