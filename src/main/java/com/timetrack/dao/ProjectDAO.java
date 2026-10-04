package com.timetrack.dao;

import com.timetrack.db.DBConnection;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.Project;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Database operations for the {@code projects} table. */
public class ProjectDAO implements GenericDAO<Project> {

    @Override
    public int add(Project p) throws DatabaseException {
        String sql = "INSERT INTO projects (user_id, name, description) VALUES (?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getUserId());
            ps.setString(2, p.getName());
            ps.setString(3, p.getDescription());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not add project: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Project> findById(int id) throws DatabaseException {
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement("SELECT * FROM projects WHERE project_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load project: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Project> findAll() throws DatabaseException {
        return query("SELECT * FROM projects ORDER BY name", null);
    }

    /** All projects of one user. */
    public List<Project> findByUser(int userId) throws DatabaseException {
        return query("SELECT * FROM projects WHERE user_id = ? ORDER BY name", userId);
    }

    @Override
    public boolean update(Project p) throws DatabaseException {
        String sql = "UPDATE projects SET name = ?, description = ? WHERE project_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getDescription());
            ps.setInt(3, p.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not update project: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean delete(int id) throws DatabaseException {
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement("DELETE FROM projects WHERE project_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not delete project: " + e.getMessage(), e);
        }
    }

    private List<Project> query(String sql, Integer param) throws DatabaseException {
        List<Project> list = new ArrayList<>();
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            if (param != null) ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load projects: " + e.getMessage(), e);
        }
        return list;
    }

    private Project map(ResultSet rs) throws SQLException {
        return new Project(rs.getInt("project_id"), rs.getInt("user_id"),
                rs.getString("name"), rs.getString("description"));
    }
}
