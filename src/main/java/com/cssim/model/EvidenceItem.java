package com.cssim.model;

/**
 * A labelled piece of the simulated artifact the student inspects, e.g.
 * ("From", "it-support@paypa1-secure.com") on a phishing email, or a log line.
 */
public class EvidenceItem {

    private String label;

    private String value;

    /** "image", "video", or "audio" when this row plays a file. Null for text only. */
    private String mediaKind;

    /** Site path such as /media/ai-birthday.jpg. Never a remote URL. */
    private String mediaSrc;

    public EvidenceItem() {
    }

    public EvidenceItem(String label, String value) {
        this.label = label;
        this.value = value;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getMediaKind() {
        return mediaKind;
    }

    public void setMediaKind(String mediaKind) {
        this.mediaKind = mediaKind;
    }

    public String getMediaSrc() {
        return mediaSrc;
    }

    public void setMediaSrc(String mediaSrc) {
        this.mediaSrc = mediaSrc;
    }
}
