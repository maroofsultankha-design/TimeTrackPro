package com.timetrack.dao;

import com.timetrack.db.DBConnection;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Database operations for the {@code users} table. */
public class UserDAO implements GenericDAO<User> {

    @Override
    public int add(User u) throws DatabaseException {
        String sql = "INSERT INTO users (username, password_hash) VALUES (?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getName());
            ps.setString(2, u.getPasswordHash());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not add user: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<User> findById(int id) throws DatabaseException {
        return queryOne("SELECT * FROM users WHERE user_id = ?", id);
    }

    /** Looks a user up by unique username (used for login and duplicate checks). */
    public Optional<User> findByUsername(String username) throws DatabaseException {
        return queryOne("SELECT * FROM users WHERE username = ?", username);
    }

    @Override
    public List<User> findAll() throws DatabaseException {
        List<User> list = new ArrayList<>();
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM users ORDER BY username")) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            throw new DatabaseException("Could not load users: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public boolean update(User u) throws DatabaseException {
        String sql = "UPDATE users SET username = ?, password_hash = ? WHERE user_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, u.getName());
            ps.setString(2, u.getPasswordHash());
            ps.setInt(3, u.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not update user: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean delete(int id) throws DatabaseException {
        try (PreparedStatement ps = DBConnection.getConnection()
                .prepareStatement("DELETE FROM users WHERE user_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not delete user: " + e.getMessage(), e);
        }
    }

    private Optional<User> queryOne(String sql, Object param) throws DatabaseException {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not query user: " + e.getMessage(), e);
        }
    }

    private User map(ResultSet rs) throws SQLException {
        return new User(rs.getInt("user_id"), rs.getString("username"), rs.getString("password_hash"));
    }
}
