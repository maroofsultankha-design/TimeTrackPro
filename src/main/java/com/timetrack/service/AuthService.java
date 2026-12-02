package com.timetrack.service;

import com.timetrack.dao.UserDAO;
import com.timetrack.exception.AuthenticationException;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.User;
import com.timetrack.util.PasswordUtil;

/** Login logic: checks e-mail and password and returns the matching account. */
public class AuthService {
    private final UserDAO userDAO;

    public AuthService(UserDAO userDAO) { this.userDAO = userDAO; }

    public User login(String email, String password) throws AuthenticationException, DatabaseException {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            throw new AuthenticationException("Please enter your e-mail and password.");
        }
        // The same message for "unknown e-mail" and "wrong password" avoids leaking which accounts exist.
        User user = userDAO.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new AuthenticationException("Invalid e-mail or password."));
        if (!PasswordUtil.verify(password, user.getPasswordHash())) {
            throw new AuthenticationException("Invalid e-mail or password.");
        }
        return user;
    }
}
