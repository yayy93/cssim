package com.cssim.web.dto;

import com.cssim.model.EvidenceItem;

public record EvidenceDto(String label, String value, String mediaKind, String mediaSrc) {

    public EvidenceDto(String label, String value) {
        this(label, value, null, null);
    }

    public static EvidenceDto from(EvidenceItem item) {
        return new EvidenceDto(item.getLabel(), item.getValue(), item.getMediaKind(), item.getMediaSrc());
    }
}
