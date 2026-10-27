package com.cssim.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "labs")
public class Lab {

    @Id
    private String id;

    private String title;

    private String description;

    private Difficulty difficulty = Difficulty.BEGINNER;

    private String category;

    /**
     * Short canonical subject this lab teaches, used to group progress.
     *
     * <p>Distinct from {@link #category}, which is the shelf a lab sits on in the catalogue
     * ("Identity and Access" holds two labs). The topic is what a learner would say they are
     * good or bad at: phishing, passwords, URLs, social engineering.
     */
    private String topic;

    /** Controls the order labs appear in on the lab list screen. */
    private int displayOrder;

    private Instant createdAt = Instant.now();

    public Lab() {
    }

    public Lab(String title, String description, Difficulty difficulty, String category, int displayOrder) {
        this(title, description, difficulty, category, null, displayOrder);
    }

    public Lab(String title, String description, Difficulty difficulty, String category, String topic,
            int displayOrder) {
        this.title = title;
        this.description = description;
        this.difficulty = difficulty;
        this.category = category;
        this.topic = topic;
        this.displayOrder = displayOrder;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
