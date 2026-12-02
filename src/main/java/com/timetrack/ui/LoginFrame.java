package com.timetrack.ui;

import com.timetrack.AppContext;
import com.timetrack.exception.AuthenticationException;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.User;
import java.awt.*;
import javax.swing.*;

/** Sign-in window. Opens the Admin or the User dashboard depending on the account's role. */
public class LoginFrame extends JFrame {
    private final AppContext ctx;
    private final JTextField emailField = FormUtil.textField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JLabel status = FormUtil.statusLabel();

    public LoginFrame(AppContext ctx) {
        super("TimeTrack Pro - Sign in");
        this.ctx = ctx;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(Theme.BG);
        setLayout(new GridBagLayout());                 // centres the card at any window size

        JPanel card = Theme.card(null);
        card.setPreferredSize(new Dimension(380, 400));
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);

        JLabel title = new JLabel("TimeTrack Pro");
        title.setFont(Theme.TITLE);
        title.setForeground(Theme.INK);
        JLabel sub = FormUtil.label("Track your hours. Understand your time.");
        passwordField.setFont(Theme.BODY);
        passwordField.setPreferredSize(new Dimension(passwordField.getPreferredSize().width, 30));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; c.insets = new Insets(3, 0, 3, 0);
        c.gridy = 0; form.add(title, c);
        c.gridy = 1; c.insets = new Insets(0, 0, 18, 0); form.add(sub, c);
        c.insets = new Insets(3, 0, 3, 0);
        c.gridy = 2; form.add(FormUtil.label("E-mail"), c);
        c.gridy = 3; form.add(emailField, c);
        c.gridy = 4; c.insets = new Insets(10, 0, 3, 0); form.add(FormUtil.label("Password"), c);
        c.gridy = 5; c.insets = new Insets(3, 0, 3, 0); form.add(passwordField, c);
        JButton signIn = Theme.primaryButton("Sign in");
        c.gridy = 6; c.insets = new Insets(18, 0, 6, 0); form.add(signIn, c);
        c.gridy = 7; c.insets = new Insets(4, 0, 4, 0); form.add(status, c);
        c.gridy = 8; form.add(FormUtil.label("<html>Accounts are created by an administrator.</html>"), c);
        card.add(form, BorderLayout.CENTER);
        add(card);

        signIn.addActionListener(e -> signIn());
        getRootPane().setDefaultButton(signIn);          // Enter key signs in

        setMinimumSize(new Dimension(460, 520));
        setSize(560, 600);
        setLocationRelativeTo(null);
    }

    private void signIn() {
        try {
            User user = ctx.auth().login(emailField.getText(), new String(passwordField.getPassword()));
            JFrame next = user.isAdmin() ? new AdminDashboard(ctx, user) : new UserDashboard(ctx, user);
            next.setVisible(true);
            dispose();
        } catch (AuthenticationException | DatabaseException e) {
            FormUtil.showError(status, e.getMessage());
            passwordField.setText("");
        }
    }
}
