package com.timetrack.model;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * One block of work: who worked, on which date, from when to when, and on what.
 * The inherited {@code name} holds the task description.
 */
public class TimeLog extends BaseEntity {
    private int userId;
    private String userName;      // filled by joined queries (for tables and reports)
    private LocalDate logDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private double hours;

    public TimeLog(int id, int userId, LocalDate logDate, LocalTime startTime, LocalTime endTime, String task) {
        super(id, task);
        this.userId = userId;
        this.logDate = logDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.hours = calculateHours(startTime, endTime);
    }

    /** Hours between two times, rounded to 2 decimals (e.g. 09:00-10:30 -> 1.5). */
    public static double calculateHours(LocalTime start, LocalTime end) {
        long minutes = Duration.between(start, end).toMinutes();
        return Math.round(minutes / 60.0 * 100) / 100.0;
    }

    public String getTask() { return name; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public LocalDate getLogDate() { return logDate; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public double getHours() { return hours; }
    public void setHours(double hours) { this.hours = hours; }

    @Override
    public String getSummary() {
        return String.format("%s  %s  (%.2f h)", logDate, name, hours);
    }
}
