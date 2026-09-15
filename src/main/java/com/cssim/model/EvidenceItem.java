package com.cssim.model;

/**
 * A labelled piece of the simulated artifact the student inspects, e.g.
 * ("From", "it-support@paypa1-secure.com") on a phishing email, or a log line.
 */
public class EvidenceItem {

    private String label;

    private String value;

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
}
