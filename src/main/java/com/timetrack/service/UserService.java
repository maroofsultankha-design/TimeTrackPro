package com.timetrack.service;

import com.timetrack.dao.UserDAO;
import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.ValidationException;
import com.timetrack.model.Role;
import com.timetrack.model.User;
import com.timetrack.util.PasswordUtil;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** Admin feature: create, edit and delete user accounts. Every method returns a confirmation message. */
public class UserService {
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final int MIN_PASSWORD = 6;

    private final UserDAO userDAO;

    public UserService(UserDAO userDAO) { this.userDAO = userDAO; }

    public List<User> listUsers() throws DatabaseException { return userDAO.findAll(); }

    public String createUser(String name, String email, Role role, String password)
            throws ValidationException, DatabaseException {
        validateDetails(name, email, role);
        if (password == null || password.length() < MIN_PASSWORD) {
            throw new ValidationException("Password must be at least " + MIN_PASSWORD + " characters.");
        }
        String cleanEmail = email.trim().toLowerCase();
        if (userDAO.findByEmail(cleanEmail).isPresent()) {
            throw new ValidationException("An account with this e-mail already exists.");
        }
        userDAO.add(new User(0, name.trim(), cleanEmail, PasswordUtil.hash(password), role));
        return "User '" + name.trim() + "' created successfully.";
    }

    /** Updates details; a blank newPassword keeps the current password. */
    public String updateUser(int id, String name, String email, Role role, String newPassword)
            throws ValidationException, DatabaseException {
        validateDetails(name, email, role);
        String cleanEmail = email.trim().toLowerCase();
        Optional<User> sameEmail = userDAO.findByEmail(cleanEmail);
        if (sameEmail.isPresent() && sameEmail.get().getId() != id) {
            throw new ValidationException("Another account already uses this e-mail.");
        }
        String hash = "";
        if (newPassword != null && !newPassword.isEmpty()) {
            if (newPassword.length() < MIN_PASSWORD) {
                throw new ValidationException("Password must be at least " + MIN_PASSWORD + " characters.");
            }
            hash = PasswordUtil.hash(newPassword);
        }
        if (!userDAO.update(new User(id, name.trim(), cleanEmail, hash, role))) {
            throw new ValidationException("User not found - it may have been deleted.");
        }
        return "User '" + name.trim() + "' updated successfully.";
    }

    public String deleteUser(int id, int currentAdminId) throws ValidationException, DatabaseException {
        if (id == currentAdminId) throw new ValidationException("You cannot delete your own account.");
        if (!userDAO.delete(id)) throw new ValidationException("User not found - it may already be deleted.");
        return "User deleted successfully (their time logs were removed too).";
    }

    private void validateDetails(String name, String email, Role role) throws ValidationException {
        if (name == null || name.isBlank()) throw new ValidationException("Name is required.");
        if (name.trim().length() > 100) throw new ValidationException("Name is too long (max 100 characters).");
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            throw new ValidationException("Please enter a valid e-mail address.");
        }
        if (role == null) throw new ValidationException("Please choose a role.");
    }
}
