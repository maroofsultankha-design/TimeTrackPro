package com.timetrack.dao;

import com.timetrack.db.DBConnection;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.Task;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Database operations for the {@code tasks} table. */
public class TaskDAO implements GenericDAO<Task> {

    @Override
    public int add(Task t) throws DatabaseException {
        String sql = "INSERT INTO tasks (project_id, title, status) VALUES (?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, t.getProjectId());
            ps.setString(2, t.getName());
            ps.setString(3, t.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not add task: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Task> findById(int id) throws DatabaseException {
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement("SELECT * FROM tasks WHERE task_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load task: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Task> findAll() throws DatabaseException {
        return query("SELECT * FROM tasks ORDER BY title", null);
    }

    /** All tasks of one project. */
    public List<Task> findByProject(int projectId) throws DatabaseException {
        return query("SELECT * FROM tasks WHERE project_id = ? ORDER BY status, title", projectId);
    }

    @Override
    public boolean update(Task t) throws DatabaseException {
        String sql = "UPDATE tasks SET title = ?, status = ? WHERE task_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, t.getName());
            ps.setString(2, t.getStatus().name());
            ps.setInt(3, t.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not update task: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean delete(int id) throws DatabaseException {
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement("DELETE FROM tasks WHERE task_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not delete task: " + e.getMessage(), e);
        }
    }

    private List<Task> query(String sql, Integer param) throws DatabaseException {
        List<Task> list = new ArrayList<>();
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            if (param != null) ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load tasks: " + e.getMessage(), e);
        }
        return list;
    }

    private Task map(ResultSet rs) throws SQLException {
        return new Task(rs.getInt("task_id"), rs.getInt("project_id"), rs.getString("title"),
                Task.Status.valueOf(rs.getString("status")));
    }
}
