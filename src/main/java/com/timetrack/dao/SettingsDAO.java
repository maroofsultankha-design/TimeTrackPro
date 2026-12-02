package com.timetrack.dao;

import com.timetrack.db.DBConnection;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.SystemSettings;
import java.sql.*;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

/** Reads and writes the key/value rows of the {@code system_settings} table. */
public class SettingsDAO {

    /** Loads the settings; keys missing from the database keep their default value. */
    public SystemSettings load() throws DatabaseException {
        Map<String, String> kv = new HashMap<>();
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement("SELECT setting_key, setting_value FROM system_settings");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) kv.put(rs.getString(1), rs.getString(2));
        } catch (SQLException e) {
            throw new DatabaseException("Could not load settings: " + e.getMessage(), e);
        }
        SystemSettings s = new SystemSettings();
        try {
            if (kv.containsKey("work_start"))    s.setWorkStart(LocalTime.parse(kv.get("work_start")));
            if (kv.containsKey("work_end"))      s.setWorkEnd(LocalTime.parse(kv.get("work_end")));
            if (kv.containsKey("daily_hours"))   s.setDailyHours(Double.parseDouble(kv.get("daily_hours")));
            if (kv.containsKey("break_start"))   s.setBreakStart(LocalTime.parse(kv.get("break_start")));
            if (kv.containsKey("break_minutes")) s.setBreakMinutes(Integer.parseInt(kv.get("break_minutes")));
        } catch (RuntimeException e) {
            throw new DatabaseException("Stored settings are corrupt: " + e.getMessage(), e);
        }
        return s;
    }

    /** Saves all settings in one transaction (insert or overwrite). */
    public void save(SystemSettings s) throws DatabaseException {
        String sql = "INSERT INTO system_settings (setting_key, setting_value) VALUES (?, ?) "
                   + "ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value)";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            c.setAutoCommit(false);
            put(ps, "work_start", s.getWorkStart().toString());
            put(ps, "work_end", s.getWorkEnd().toString());
            put(ps, "daily_hours", String.valueOf(s.getDailyHours()));
            put(ps, "break_start", s.getBreakStart().toString());
            put(ps, "break_minutes", String.valueOf(s.getBreakMinutes()));
            ps.executeBatch();
            c.commit();
        } catch (SQLException e) {
            try { c.rollback(); } catch (SQLException ignored) { /* connection already broken */ }
            throw new DatabaseException("Could not save settings: " + e.getMessage(), e);
        } finally {
            try { c.setAutoCommit(true); } catch (SQLException ignored) { /* nothing to restore */ }
        }
    }

    private void put(PreparedStatement ps, String key, String value) throws SQLException {
        ps.setString(1, key);
        ps.setString(2, value);
        ps.addBatch();
    }
}
