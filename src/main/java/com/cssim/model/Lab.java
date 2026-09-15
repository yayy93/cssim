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

    /** Controls the order labs appear in on the lab list screen. */
    private int displayOrder;

    private Instant createdAt = Instant.now();

    public Lab() {
    }

    public Lab(String title, String description, Difficulty difficulty, String category, int displayOrder) {
        this.title = title;
        this.description = description;
        this.difficulty = difficulty;
        this.category = category;
        this.displayOrder = displayOrder;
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
