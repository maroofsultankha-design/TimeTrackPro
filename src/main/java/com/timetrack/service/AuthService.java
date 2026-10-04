package com.timetrack.service;

import com.timetrack.dao.UserDAO;
import com.timetrack.exception.AuthenticationException;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.User;
import com.timetrack.util.PasswordUtil;

/** Registration and login business rules. */
public class AuthService {
    private final UserDAO userDAO;

    public AuthService(UserDAO userDAO) { this.userDAO = userDAO; }

    /** Creates a new account after validating the input. */
    public User register(String username, String password) throws AuthenticationException, DatabaseException {
        if (username == null || username.trim().length() < 3)
            throw new AuthenticationException("Username must have at least 3 characters.");
        if (password == null || password.length() < 4)
            throw new AuthenticationException("Password must have at least 4 characters.");
        String name = username.trim();
        if (userDAO.findByUsername(name).isPresent())
            throw new AuthenticationException("That username is already taken.");

        User user = new User(0, name, PasswordUtil.hash(password));
        user.setId(userDAO.add(user));
        return user;
    }

    /** Returns the user when the credentials are valid. */
    public User login(String username, String password) throws AuthenticationException, DatabaseException {
        User user = userDAO.findByUsername(username == null ? "" : username.trim())
                .orElseThrow(() -> new AuthenticationException("Invalid username or password."));
        if (!PasswordUtil.verify(password == null ? "" : password, user.getPasswordHash()))
            throw new AuthenticationException("Invalid username or password.");
        return user;
    }
}
