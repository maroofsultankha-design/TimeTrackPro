package com.timetrack.dao;

import com.timetrack.db.DBConnection;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.TimeLog;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Database operations for the {@code time_logs} table (joined with users for display names). */
public class TimeLogDAO implements GenericDAO<TimeLog> {
    private static final String SELECT =
            "SELECT t.log_id, t.user_id, u.name AS user_name, t.log_date, t.start_time, t.end_time, "
          + "t.hours, t.task_description FROM time_logs t JOIN users u ON u.user_id = t.user_id";

    @Override
    public int add(TimeLog log) throws DatabaseException {
        String sql = "INSERT INTO time_logs (user_id, log_date, start_time, end_time, hours, task_description) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, log);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            throw new DatabaseException("Time log was saved but no id was returned.");
        } catch (SQLException e) {
            throw new DatabaseException("Could not save the time log: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<TimeLog> findById(int id) throws DatabaseException {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(SELECT + " WHERE t.log_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load the time log: " + e.getMessage(), e);
        }
    }

    @Override
    public List<TimeLog> findAll() throws DatabaseException {
        return search(null, null, null, null);
    }

    /**
     * Flexible query used by every screen. Any argument may be null/blank = "no filter".
     * @param userId       only this user's logs
     * @param from         first date (inclusive)
     * @param to           last date (inclusive)
     * @param taskContains text that must appear in the task description
     */
    public List<TimeLog> search(Integer userId, LocalDate from, LocalDate to, String taskContains)
            throws DatabaseException {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (userId != null) { sql.append(" AND t.user_id = ?"); params.add(userId); }
        if (from != null)   { sql.append(" AND t.log_date >= ?"); params.add(Date.valueOf(from)); }
        if (to != null)     { sql.append(" AND t.log_date <= ?"); params.add(Date.valueOf(to)); }
        if (taskContains != null && !taskContains.isBlank()) {
            sql.append(" AND t.task_description LIKE ?");
            params.add("%" + taskContains.trim() + "%");
        }
        sql.append(" ORDER BY t.log_date DESC, t.start_time DESC");

        List<TimeLog> list = new ArrayList<>();
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Could not load time logs: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean update(TimeLog log) throws DatabaseException {
        String sql = "UPDATE time_logs SET user_id = ?, log_date = ?, start_time = ?, end_time = ?, "
                   + "hours = ?, task_description = ? WHERE log_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            bind(ps, log);
            ps.setInt(7, log.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not update the time log: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean delete(int id) throws DatabaseException {
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement("DELETE FROM time_logs WHERE log_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not delete the time log: " + e.getMessage(), e);
        }
    }

    private void bind(PreparedStatement ps, TimeLog log) throws SQLException {
        ps.setInt(1, log.getUserId());
        ps.setDate(2, Date.valueOf(log.getLogDate()));
        ps.setTime(3, Time.valueOf(log.getStartTime()));
        ps.setTime(4, Time.valueOf(log.getEndTime()));
        ps.setDouble(5, log.getHours());
        ps.setString(6, log.getTask());
    }

    private TimeLog map(ResultSet rs) throws SQLException {
        TimeLog log = new TimeLog(rs.getInt("log_id"), rs.getInt("user_id"),
                rs.getDate("log_date").toLocalDate(), rs.getTime("start_time").toLocalTime(),
                rs.getTime("end_time").toLocalTime(), rs.getString("task_description"));
        log.setHours(rs.getDouble("hours"));
        log.setUserName(rs.getString("user_name"));
        return log;
    }
}
