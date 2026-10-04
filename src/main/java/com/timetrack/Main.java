package com.timetrack;

import com.timetrack.db.DBConnection;
import com.timetrack.exception.DatabaseException;
import com.timetrack.ui.LoginFrame;
import javax.swing.*;

/** Application entry point: verifies the database connection, then opens the login window. */
public class Main {
    public static void main(String[] args) {
        try {
            // Cross-platform look & feel so our colours are honoured on every OS
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // fall back to the default look & feel
        }
        SwingUtilities.invokeLater(() -> {
            try {
                DBConnection.getConnection();                 // fail fast if MySQL is unreachable
                new LoginFrame().setVisible(true);
            } catch (DatabaseException e) {
                JOptionPane.showMessageDialog(null,
                        e.getMessage() + "\n\nCheck db.properties and make sure MySQL is running.",
                        "Database error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
