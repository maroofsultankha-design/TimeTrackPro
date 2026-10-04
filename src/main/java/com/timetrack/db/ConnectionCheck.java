package com.timetrack.db;

import com.timetrack.exception.DatabaseException;
import java.sql.Connection;
import java.sql.SQLException;

/** Stand-alone check used for the review demo (prints a screenshot-friendly result). */
public class ConnectionCheck {
    public static void main(String[] args) {
        try {
            Connection c = DBConnection.getConnection();
            System.out.println("SUCCESS: connected to " + c.getMetaData().getURL());
            System.out.println("Database product: " + c.getMetaData().getDatabaseProductName()
                    + " " + c.getMetaData().getDatabaseProductVersion());
            DBConnection.close();
        } catch (DatabaseException | SQLException e) {
            System.out.println("FAILED: " + e.getMessage());
        }
    }
}
