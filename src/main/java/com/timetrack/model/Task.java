package com.timetrack.model;

/** A unit of work inside a project. */
public class Task extends BaseEntity {
    /** Lifecycle of a task. */
    public enum Status { OPEN, DONE }

    private int projectId;
    private Status status;

    public Task(int id, int projectId, String title, Status status) {
        super(id, title);
        this.projectId = projectId;
        this.status = status;
    }

    public int getProjectId() { return projectId; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    @Override public String getSummary() { return "Task: " + name + " [" + status + "]"; }

    /** Finished tasks get a visible suffix in the list. */
    @Override public String toString() { return status == Status.DONE ? name + "  (done)" : name; }
}
