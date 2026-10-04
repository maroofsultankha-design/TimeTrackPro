package com.timetrack.model;

/** An application user. {@code name} holds the username. */
public class User extends BaseEntity {
    private String passwordHash;

    public User(int id, String username, String passwordHash) {
        super(id, username);
        this.passwordHash = passwordHash;
    }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    @Override public String getSummary() { return "User: " + name; }
}
