package com.timetrack.ui;

import com.timetrack.dao.UserDAO;
import com.timetrack.exception.AuthenticationException;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.User;
import com.timetrack.service.AuthService;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Login / registration window. GridBagLayout keeps the form centred at any window size. */
public class LoginFrame extends JFrame {
    private final AuthService auth = new AuthService(new UserDAO());
    private final JTextField userField = new JTextField(18);
    private final JPasswordField passField = new JPasswordField(18);
    private final JLabel messageLabel = new JLabel(" ");

    public LoginFrame() {
        super("TimeTrack Pro - Sign in");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(420, 460));
        setSize(480, 520);
        setLocationRelativeTo(null);

        JPanel background = new JPanel(new GridBagLayout());   // centres the card
        background.setBackground(Theme.BG);
        background.add(buildCard());
        setContentPane(background);
        getRootPane().setDefaultButton(null);
    }

    private JPanel buildCard() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Theme.CARD);
        card.setBorder(new EmptyBorder(30, 36, 30, 36));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(5, 0, 5, 0);

        JLabel title = new JLabel("TimeTrack Pro");
        title.setFont(Theme.TITLE);
        title.setForeground(Theme.INK);
        c.gridy = 0; card.add(title, c);

        JLabel sub = new JLabel("Track every minute that matters");
        sub.setFont(Theme.BODY);
        sub.setForeground(Theme.MUTED);
        c.gridy = 1; c.insets = new Insets(0, 0, 18, 0); card.add(sub, c);

        c.insets = new Insets(5, 0, 2, 0);
        c.gridy = 2; card.add(label("Username"), c);
        c.gridy = 3; c.insets = new Insets(0, 0, 8, 0); card.add(userField, c);
        c.gridy = 4; c.insets = new Insets(5, 0, 2, 0); card.add(label("Password"), c);
        c.gridy = 5; c.insets = new Insets(0, 0, 8, 0); card.add(passField, c);
        for (JTextField f : new JTextField[] {userField, passField}) {
            f.setFont(Theme.BODY);
            f.setPreferredSize(new Dimension(260, 34));
        }

        messageLabel.setForeground(Theme.DANGER);
        messageLabel.setFont(Theme.BODY);
        c.gridy = 6; card.add(messageLabel, c);

        JButton login = Theme.primaryButton("Sign in");
        login.addActionListener(e -> doLogin());
        JButton register = Theme.secondaryButton("Create account");
        register.addActionListener(e -> doRegister());
        c.gridy = 7; c.insets = new Insets(8, 0, 4, 0); card.add(login, c);
        c.gridy = 8; c.insets = new Insets(4, 0, 0, 0); card.add(register, c);

        passField.addActionListener(e -> doLogin());   // Enter key signs in
        return card;
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.BODY);
        l.setForeground(Theme.TEXT);
        return l;
    }

    private void doLogin() {
        try {
            User user = auth.login(userField.getText(), new String(passField.getPassword()));
            new DashboardFrame(user).setVisible(true);
            dispose();
        } catch (AuthenticationException ex) {
            messageLabel.setText(ex.getMessage());
        } catch (DatabaseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Database error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doRegister() {
        try {
            auth.register(userField.getText(), new String(passField.getPassword()));
            messageLabel.setForeground(Theme.TEAL);
            messageLabel.setText("Account created - you can sign in now.");
        } catch (AuthenticationException ex) {
            messageLabel.setForeground(Theme.DANGER);
            messageLabel.setText(ex.getMessage());
        } catch (DatabaseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Database error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
