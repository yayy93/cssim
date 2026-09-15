package com.cssim.web.dto;

import jakarta.validation.constraints.NotBlank;

public record StartAttemptRequest(@NotBlank String labId) {
}
