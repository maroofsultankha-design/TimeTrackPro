package com.timetrack.dao;

import com.timetrack.db.DBConnection;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.Role;
import com.timetrack.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Database operations for the {@code users} table (all queries use PreparedStatement). */
public class UserDAO implements GenericDAO<User> {
    private static final String COLUMNS = "user_id, name, email, password_hash, role, created_at";

    @Override
    public int add(User u) throws DatabaseException {
        String sql = "INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getName());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPasswordHash());
            ps.setString(4, u.getRole().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            throw new DatabaseException("User was saved but no id was returned.");
        } catch (SQLException e) {
            throw new DatabaseException("Could not save the user: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<User> findById(int id) throws DatabaseException {
        return queryOne("SELECT " + COLUMNS + " FROM users WHERE user_id = ?", id);
    }

    /** Finds an account by its (unique) e-mail address; used for login and duplicate checks. */
    public Optional<User> findByEmail(String email) throws DatabaseException {
        return queryOne("SELECT " + COLUMNS + " FROM users WHERE email = ?", email);
    }

    @Override
    public List<User> findAll() throws DatabaseException {
        List<User> list = new ArrayList<>();
        String sql = "SELECT " + COLUMNS + " FROM users ORDER BY name";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Could not load users: " + e.getMessage(), e);
        }
    }

    /** Updates name, e-mail and role; the password changes only when a new hash is supplied. */
    @Override
    public boolean update(User u) throws DatabaseException {
        String sql = "UPDATE users SET name = ?, email = ?, role = ?, "
                   + "password_hash = COALESCE(?, password_hash) WHERE user_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, u.getName());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getRole().name());
            String hash = u.getPasswordHash();
            ps.setString(4, (hash == null || hash.isEmpty()) ? null : hash);
            ps.setInt(5, u.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not update the user: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean delete(int id) throws DatabaseException {
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement("DELETE FROM users WHERE user_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not delete the user: " + e.getMessage(), e);
        }
    }

    private Optional<User> queryOne(String sql, Object param) throws DatabaseException {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load the user: " + e.getMessage(), e);
        }
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User(rs.getInt("user_id"), rs.getString("name"), rs.getString("email"),
                rs.getString("password_hash"), Role.fromDb(rs.getString("role")));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) u.setCreatedAt(created.toLocalDateTime());
        return u;
    }
}
