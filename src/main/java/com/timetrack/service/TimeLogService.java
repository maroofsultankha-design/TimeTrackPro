package com.timetrack.service;

import com.timetrack.dao.TimeLogDAO;
import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.ValidationException;
import com.timetrack.model.TimeLog;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Business rules for time logs: validation, overlap detection and confirmation messages. */
public class TimeLogService {
    private static final int MAX_TASK_LENGTH = 255;
    private final TimeLogDAO logDAO;

    public TimeLogService(TimeLogDAO logDAO) { this.logDAO = logDAO; }

    public String addLog(int userId, LocalDate date, LocalTime start, LocalTime end, String task)
            throws ValidationException, DatabaseException {
        TimeLog log = new TimeLog(0, userId, date, start, end, clean(task));
        validate(log);
        logDAO.add(log);
        return String.format("Time log saved: %.2f h on %s.", log.getHours(), date);
    }

    public String updateLog(int logId, int userId, LocalDate date, LocalTime start, LocalTime end, String task)
            throws ValidationException, DatabaseException {
        TimeLog log = new TimeLog(logId, userId, date, start, end, clean(task));
        validate(log);
        if (!logDAO.update(log)) throw new ValidationException("Time log not found - it may have been deleted.");
        return "Time log updated successfully.";
    }

    public String deleteLog(int logId) throws ValidationException, DatabaseException {
        if (!logDAO.delete(logId)) throw new ValidationException("Time log not found - it may already be deleted.");
        return "Time log deleted successfully.";
    }

    /** Any argument may be null = no filter. */
    public List<TimeLog> search(Integer userId, LocalDate from, LocalDate to, String task)
            throws DatabaseException {
        return logDAO.search(userId, from, to, task);
    }

    private String clean(String task) { return task == null ? "" : task.trim(); }

    private void validate(TimeLog log) throws ValidationException, DatabaseException {
        if (log.getTask().isEmpty()) throw new ValidationException("Please describe the task.");
        if (log.getTask().length() > MAX_TASK_LENGTH) {
            throw new ValidationException("Task description is too long (max " + MAX_TASK_LENGTH + " characters).");
        }
        if (log.getLogDate() == null) throw new ValidationException("Please choose a date.");
        if (log.getLogDate().isAfter(LocalDate.now())) throw new ValidationException("The date cannot be in the future.");
        if (!log.getEndTime().isAfter(log.getStartTime())) {
            throw new ValidationException("End time must be after start time.");
        }
        // Two logs of the same person must not overlap on the same day.
        for (TimeLog other : logDAO.search(log.getUserId(), log.getLogDate(), log.getLogDate(), null)) {
            boolean overlaps = log.getStartTime().isBefore(other.getEndTime())
                            && other.getStartTime().isBefore(log.getEndTime());
            if (other.getId() != log.getId() && overlaps) {
                throw new ValidationException("This overlaps with an existing log ("
                        + other.getStartTime() + "-" + other.getEndTime() + ": " + other.getTask() + ").");
            }
        }
    }
}
