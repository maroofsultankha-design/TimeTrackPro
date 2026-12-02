package com.timetrack.db;

import com.timetrack.exception.DatabaseException;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns the JDBC connections of the application.
 * <p>
 * Every thread gets its own connection (a {@link ThreadLocal}), so web requests that run in
 * parallel inside the servlet container never share a transaction. A desktop (Swing) run simply
 * uses one connection per thread as before.
 * <p>
 * Settings are searched in this order: system property {@code timetrack.config}, environment
 * variable {@code TIMETRACK_CONFIG}, {@code db.properties} in the working directory,
 * {@code db.properties} on the class path (WEB-INF/classes), then built-in defaults.
 */
public final class DBConnection {
    private static final String CONFIG_FILE = "db.properties";
    private static final Properties CONFIG = loadConfig();
    private static final ThreadLocal<Connection> CURRENT = new ThreadLocal<>();
    /** Every connection ever opened, so that {@link #closeAll()} can release them on shutdown. */
    private static final Map<Connection, Boolean> OPEN = new ConcurrentHashMap<>();

    private DBConnection() { }

    private static Properties loadConfig() {
        Properties p = new Properties();
        // sensible defaults for a local MySQL server
        p.setProperty("db.url", "jdbc:mysql://localhost:3306/timetracker");
        p.setProperty("db.user", "root");
        p.setProperty("db.password", "");

        String explicit = System.getProperty("timetrack.config", System.getenv("TIMETRACK_CONFIG"));
        File[] candidates = explicit != null
                ? new File[]{new File(explicit), new File(CONFIG_FILE)}
                : new File[]{new File(CONFIG_FILE)};
        for (File f : candidates) {
            if (f.isFile()) {
                try (InputStream in = new FileInputStream(f)) {
                    p.load(in);
                    return p;
                } catch (IOException e) {
                    System.err.println("[DB] Could not read " + f + ": " + e.getMessage());
                }
            }
        }
        try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (in != null) {
                p.load(in);
                return p;
            }
        } catch (IOException e) {
            System.err.println("[DB] Could not read class-path " + CONFIG_FILE + ": " + e.getMessage());
        }
        System.err.println("[DB] " + CONFIG_FILE + " not found - using defaults.");
        return p;
    }

    /** Returns this thread's connection, (re)opening it when needed. */
    public static Connection getConnection() throws DatabaseException {
        try {
            Connection c = CURRENT.get();
            if (c == null || c.isClosed() || !c.isValid(2)) {
                if (c != null) OPEN.remove(c);
                c = DriverManager.getConnection(
                        CONFIG.getProperty("db.url"),
                        CONFIG.getProperty("db.user"),
                        CONFIG.getProperty("db.password"));
                CURRENT.set(c);
                OPEN.put(c, Boolean.TRUE);
            }
            return c;
        } catch (SQLException e) {
            throw new DatabaseException("Could not connect to the database: " + e.getMessage(), e);
        }
    }

    /** Closes the connection of the calling thread. */
    public static void close() {
        Connection c = CURRENT.get();
        CURRENT.remove();
        if (c != null) {
            OPEN.remove(c);
            closeQuietly(c);
        }
    }

    /** Closes every connection (call when the application or web context shuts down). */
    public static void closeAll() {
        for (Connection c : OPEN.keySet()) closeQuietly(c);
        OPEN.clear();
        CURRENT.remove();
    }

    private static void closeQuietly(Connection c) {
        try {
            if (!c.isClosed()) c.close();
        } catch (SQLException ignored) {
            // nothing useful to do while shutting down
        }
    }
}
