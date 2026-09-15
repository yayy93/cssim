package com.cssim.web.dto;

import com.cssim.model.EvidenceItem;

public record EvidenceDto(String label, String value) {

    public static EvidenceDto from(EvidenceItem item) {
        return new EvidenceDto(item.getLabel(), item.getValue());
    }
}
