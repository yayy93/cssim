package com.cssim.model;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * One decision point inside a lab. Answer options are embedded rather than stored in a
 * separate collection: they are only ever read together with their scenario.
 */
@Document(collection = "scenarios")
public class Scenario {

    @Id
    private String id;

    @Indexed
    private String labId;

    /** Position of this scenario within its lab, ascending. */
    private int orderIndex;

    private ScenarioType type = ScenarioType.MULTIPLE_CHOICE;

    private String title;

    /** The situation and instructions shown above the evidence panel. */
    private String scenarioText;

    /** The simulated artifact under inspection (email headers, a URL, log lines...). */
    private List<EvidenceItem> evidence = new ArrayList<>();

    /** Shown after the student answers, whether they were right or wrong (FR-8). */
    private String explanation;

    private int points = 10;

    private List<AnswerOption> options = new ArrayList<>();

    public Scenario() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLabId() {
        return labId;
    }

    public void setLabId(String labId) {
        this.labId = labId;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }

    public ScenarioType getType() {
        return type;
    }

    public void setType(ScenarioType type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getScenarioText() {
        return scenarioText;
    }

    public void setScenarioText(String scenarioText) {
        this.scenarioText = scenarioText;
    }

    public List<EvidenceItem> getEvidence() {
        return evidence;
    }

    public void setEvidence(List<EvidenceItem> evidence) {
        this.evidence = evidence == null ? new ArrayList<>() : evidence;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public int getPoints() {
        return points;
    }

    public void setPoints(int points) {
        this.points = points;
    }

    public List<AnswerOption> getOptions() {
        return options;
    }

    public void setOptions(List<AnswerOption> options) {
        this.options = options == null ? new ArrayList<>() : options;
    }

    /** @return the option marked correct, or null if the scenario is misconfigured. */
    public AnswerOption correctOption() {
        return options.stream().filter(AnswerOption::isCorrect).findFirst().orElse(null);
    }
}
