package com.timetrack.model;

import com.timetrack.util.TimeUtil;
import java.time.LocalDateTime;

/** One tracked work session for a task. */
public class TimeEntry implements Trackable {
    private int id;
    private final int taskId;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private final long durationSeconds;

    // Display-only fields filled by joined queries (not stored in time_entries)
    private String taskTitle;
    private String projectName;

    public TimeEntry(int id, int taskId, LocalDateTime startTime, LocalDateTime endTime, long durationSeconds) {
        this.id = id;
        this.taskId = taskId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationSeconds = durationSeconds;
    }

    @Override public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getTaskId() { return taskId; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public long getDurationSeconds() { return durationSeconds; }
    public String getTaskTitle() { return taskTitle; }
    public String getProjectName() { return projectName; }

    public void setLabels(String projectName, String taskTitle) {
        this.projectName = projectName;
        this.taskTitle = taskTitle;
    }

    @Override public String getSummary() {
        return (taskTitle == null ? "Task #" + taskId : taskTitle) + " - " + TimeUtil.formatHMS(durationSeconds);
    }
}
