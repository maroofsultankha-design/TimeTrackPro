package com.timetrack.model;

import java.time.LocalDateTime;

/** An account: either an Admin (manages the system) or a User (logs work hours). */
public class User extends BaseEntity {
    private String email;
    private String passwordHash;
    private Role role;
    private LocalDateTime createdAt;

    public User(int id, String name, String email, String passwordHash, Role role) {
        super(id, name);
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public boolean isAdmin() { return role == Role.ADMIN; }

    @Override
    public String getSummary() { return name + " <" + email + "> [" + role + "]"; }
}
