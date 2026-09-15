package com.cssim.web.dto;

import com.cssim.model.AnswerOption;

/** An answer option as the student sees it: no {@code correct} flag. */
public record OptionDto(String id, String text) {

    public static OptionDto from(AnswerOption option) {
        return new OptionDto(option.getId(), option.getText());
    }
}
