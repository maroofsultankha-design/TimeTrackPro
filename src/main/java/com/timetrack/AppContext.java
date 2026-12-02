package com.timetrack;

import com.timetrack.dao.SettingsDAO;
import com.timetrack.dao.TimeLogDAO;
import com.timetrack.dao.UserDAO;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.SystemSettings;
import com.timetrack.service.*;

/**
 * Wires DAOs and services together once (simple dependency injection).
 * The UI only talks to services, never to JDBC directly.
 */
public class AppContext {
    private final UserDAO userDAO;
    private final TimeLogDAO timeLogDAO;
    private final SettingsDAO settingsDAO;
    private final AuthService authService;
    private final UserService userService;
    private final TimeLogService timeLogService;
    private final SettingsService settingsService;
    private final ReportService reportService;

    public AppContext(UserDAO userDAO, TimeLogDAO timeLogDAO, SettingsDAO settingsDAO) {
        this.userDAO = userDAO;
        this.timeLogDAO = timeLogDAO;
        this.settingsDAO = settingsDAO;
        this.authService = new AuthService(userDAO);
        this.userService = new UserService(userDAO);
        this.timeLogService = new TimeLogService(timeLogDAO);
        this.settingsService = new SettingsService(settingsDAO);
        this.reportService = new ReportService();
    }

    /** Production wiring: real DAOs that talk to MySQL. */
    public static AppContext createDefault() {
        return new AppContext(new UserDAO(), new TimeLogDAO(), new SettingsDAO());
    }

    /** Expected hours per day from the system settings (8 h if the settings cannot be read). */
    public double dailyTarget() {
        try {
            return settingsService.get().getDailyHours();
        } catch (DatabaseException e) {
            return new SystemSettings().getDailyHours();
        }
    }

    public AuthService auth() { return authService; }
    public UserService users() { return userService; }
    public TimeLogService logs() { return timeLogService; }
    public SettingsService settings() { return settingsService; }
    public ReportService reports() { return reportService; }
}
