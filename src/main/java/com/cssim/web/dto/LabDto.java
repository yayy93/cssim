package com.cssim.web.dto;

import com.cssim.model.Difficulty;
import com.cssim.model.Lab;

public record LabDto(
        String id,
        String title,
        String description,
        Difficulty difficulty,
        String category,
        String topic,
        int displayOrder,
        long scenarioCount,
        int totalPoints) {

    public static LabDto from(Lab lab, long scenarioCount, int totalPoints) {
        return new LabDto(lab.getId(), lab.getTitle(), lab.getDescription(), lab.getDifficulty(),
                lab.getCategory(), lab.getTopic(), lab.getDisplayOrder(), scenarioCount, totalPoints);
    }
}
