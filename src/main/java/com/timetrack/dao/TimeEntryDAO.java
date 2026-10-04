package com.timetrack.dao;

import com.timetrack.db.DBConnection;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.TimeEntry;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Database operations for the {@code time_entries} table. */
public class TimeEntryDAO implements GenericDAO<TimeEntry> {

    @Override
    public int add(TimeEntry e) throws DatabaseException {
        String sql = "INSERT INTO time_entries (task_id, start_time, end_time, duration_seconds) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, e.getTaskId());
            ps.setTimestamp(2, Timestamp.valueOf(e.getStartTime()));
            ps.setTimestamp(3, e.getEndTime() == null ? null : Timestamp.valueOf(e.getEndTime()));
            ps.setLong(4, e.getDurationSeconds());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        } catch (SQLException ex) {
            throw new DatabaseException("Could not save time entry: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<TimeEntry> findById(int id) throws DatabaseException {
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement("SELECT * FROM time_entries WHERE entry_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DatabaseException("Could not load time entry: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<TimeEntry> findAll() throws DatabaseException {
        List<TimeEntry> list = new ArrayList<>();
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM time_entries ORDER BY start_time DESC")) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException ex) {
            throw new DatabaseException("Could not load time entries: " + ex.getMessage(), ex);
        }
        return list;
    }

    /**
     * All sessions of one user (newest first), joined with task and project names
     * so the report screen can show readable labels.
     */
    public List<TimeEntry> findByUser(int userId) throws DatabaseException {
        String sql = "SELECT e.*, t.title, p.name AS project_name FROM time_entries e "
                + "JOIN tasks t ON e.task_id = t.task_id "
                + "JOIN projects p ON t.project_id = p.project_id "
                + "WHERE p.user_id = ? ORDER BY e.start_time DESC";
        List<TimeEntry> list = new ArrayList<>();
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TimeEntry entry = map(rs);
                    entry.setLabels(rs.getString("project_name"), rs.getString("title"));
                    list.add(entry);
                }
            }
        } catch (SQLException ex) {
            throw new DatabaseException("Could not load report data: " + ex.getMessage(), ex);
        }
        return list;
    }

    /** Editing a stored session is out of scope for Review 1 (sessions are immutable). */
    @Override
    public boolean update(TimeEntry e) {
        throw new UnsupportedOperationException("Time entries are immutable");
    }

    @Override
    public boolean delete(int id) throws DatabaseException {
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement("DELETE FROM time_entries WHERE entry_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DatabaseException("Could not delete time entry: " + ex.getMessage(), ex);
        }
    }

    private TimeEntry map(ResultSet rs) throws SQLException {
        Timestamp end = rs.getTimestamp("end_time");
        LocalDateTime endTime = end == null ? null : end.toLocalDateTime();
        return new TimeEntry(rs.getInt("entry_id"), rs.getInt("task_id"),
                rs.getTimestamp("start_time").toLocalDateTime(), endTime, rs.getLong("duration_seconds"));
    }
}
