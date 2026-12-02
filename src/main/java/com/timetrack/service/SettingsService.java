package com.timetrack.service;

import com.timetrack.dao.SettingsDAO;
import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.ValidationException;
import com.timetrack.model.SystemSettings;

/** Admin feature: configure work hours and break times to match organisational policy. */
public class SettingsService {
    private final SettingsDAO settingsDAO;

    public SettingsService(SettingsDAO settingsDAO) { this.settingsDAO = settingsDAO; }

    public SystemSettings get() throws DatabaseException { return settingsDAO.load(); }

    public String save(SystemSettings s) throws ValidationException, DatabaseException {
        if (!s.getWorkEnd().isAfter(s.getWorkStart())) {
            throw new ValidationException("Work end time must be after work start time.");
        }
        if (s.getDailyHours() < 1 || s.getDailyHours() > 24) {
            throw new ValidationException("Daily work hours must be between 1 and 24.");
        }
        if (s.getBreakMinutes() < 0 || s.getBreakMinutes() > 240) {
            throw new ValidationException("Break length must be between 0 and 240 minutes.");
        }
        if (s.getBreakStart().isBefore(s.getWorkStart()) || !s.getBreakStart().isBefore(s.getWorkEnd())) {
            throw new ValidationException("Break must start inside working hours.");
        }
        settingsDAO.save(s);
        return "System settings updated successfully.";
    }
}
