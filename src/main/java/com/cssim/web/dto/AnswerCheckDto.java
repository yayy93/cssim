package com.cssim.web.dto;

/**
 * The result of grading one answer outside any attempt. The escape-room game cycles the
 * same scenarios repeatedly, which the attempt flow deliberately rejects, so it grades
 * through here instead. Nothing is stored; only the verdict comes back.
 */
public record AnswerCheckDto(
        boolean correct,
        String correctOptionId,
        String explanation,
        int points) {
}
