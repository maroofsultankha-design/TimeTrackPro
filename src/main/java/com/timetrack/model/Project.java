package com.timetrack.model;

/** A project owned by a user; groups several tasks. */
public class Project extends BaseEntity {
    private int userId;
    private String description;

    public Project(int id, int userId, String name, String description) {
        super(id, name);
        this.userId = userId;
        this.description = description;
    }

    public int getUserId() { return userId; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Override public String getSummary() { return "Project: " + name; }
}
