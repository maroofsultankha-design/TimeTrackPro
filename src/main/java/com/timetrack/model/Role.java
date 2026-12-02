package com.timetrack.model;

/** The two kinds of account in the system. */
public enum Role {
    ADMIN("Admin"), USER("User");

    private final String label;

    Role(String label) { this.label = label; }

    public String getLabel() { return label; }

    /** Converts the text stored in the database to a Role. */
    public static Role fromDb(String value) { return valueOf(value.trim().toUpperCase()); }

    @Override public String toString() { return label; }
}
