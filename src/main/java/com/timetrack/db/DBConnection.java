package com.timetrack.db;

import com.timetrack.exception.DatabaseException;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Singleton that owns the single JDBC connection of the application.
 * Settings come from {@code db.properties} in the working directory (see config/db.properties.example).
 */
public final class DBConnection {
    private static final String CONFIG_FILE = "db.properties";
    private static final Properties CONFIG = loadConfig();
    private static Connection connection;

    private DBConnection() { }

    private static Properties loadConfig() {
        Properties p = new Properties();
        // sensible defaults for a local MySQL server
        p.setProperty("db.url", "jdbc:mysql://localhost:3306/timetracker");
        p.setProperty("db.user", "root");
        p.setProperty("db.password", "");
        try (InputStream in = new FileInputStream(CONFIG_FILE)) {
            p.load(in);
        } catch (IOException e) {
            System.err.println("[DB] " + CONFIG_FILE + " not found - using defaults.");
        }
        return p;
    }

    /** Returns the shared connection, (re)opening it when needed. */
    public static synchronized Connection getConnection() throws DatabaseException {
        try {
            if (connection == null || connection.isClosed() || !connection.isValid(2)) {
                connection = DriverManager.getConnection(
                        CONFIG.getProperty("db.url"),
                        CONFIG.getProperty("db.user"),
                        CONFIG.getProperty("db.password"));
            }
            return connection;
        } catch (SQLException e) {
            throw new DatabaseException("Could not connect to the database: " + e.getMessage(), e);
        }
    }

    /** Closes the connection (call on application exit). */
    public static synchronized void close() {
        try {
            if (connection != null && !connection.isClosed()) connection.close();
        } catch (SQLException ignored) {
            // nothing useful to do while shutting down
        }
    }
}
