package com.timetrack.ui;

import com.timetrack.AppContext;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.Role;
import com.timetrack.model.User;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Admin tab: table of accounts plus a form to create, edit or delete one. */
public class UserManagementPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final User currentAdmin;
    private final DefaultTableModel model = FormUtil.tableModel("ID", "Name", "E-mail", "Role", "Created");
    private final JTable table = new JTable(model);
    private final JTextField nameField = FormUtil.textField(18);
    private final JTextField emailField = FormUtil.textField(18);
    private final JComboBox<Role> roleBox = new JComboBox<>(Role.values());
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JLabel status = FormUtil.statusLabel();
    private List<User> users = new ArrayList<>();

    public UserManagementPanel(AppContext ctx, User currentAdmin) {
        super(new BorderLayout(14, 0));
        this.ctx = ctx;
        this.currentAdmin = currentAdmin;
        setBackground(Theme.BG);
        setBorder(new javax.swing.border.EmptyBorder(14, 14, 14, 14));

        Theme.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel listCard = Theme.card("User accounts");
        listCard.add(FormUtil.scroll(table), BorderLayout.CENTER);
        add(listCard, BorderLayout.CENTER);

        roleBox.setFont(Theme.BODY);
        roleBox.setSelectedItem(Role.USER);
        passwordField.setFont(Theme.BODY);
        passwordField.setPreferredSize(new Dimension(passwordField.getPreferredSize().width, 30));
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        FormUtil.addRow(form, 0, "Name", nameField);
        FormUtil.addRow(form, 1, "E-mail", emailField);
        FormUtil.addRow(form, 2, "Role", roleBox);
        FormUtil.addRow(form, 3, "Password", passwordField);

        JButton add = Theme.primaryButton("Add user");
        JButton update = Theme.secondaryButton("Update");
        JButton delete = Theme.dangerButton("Delete");
        JButton clear = Theme.secondaryButton("Clear");
        JPanel buttons = new JPanel(new GridLayout(2, 2, 8, 8));
        buttons.setOpaque(false);
        buttons.add(add); buttons.add(update); buttons.add(delete); buttons.add(clear);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(buttons, BorderLayout.NORTH);
        south.add(status, BorderLayout.CENTER);
        south.add(FormUtil.label("<html>Leave the password empty when editing to keep the current one.</html>"), BorderLayout.SOUTH);

        JPanel formCard = Theme.card("Account details");
        formCard.setPreferredSize(new Dimension(340, 0));
        JPanel wrap = new JPanel(new BorderLayout(0, 12));
        wrap.setOpaque(false);
        wrap.add(form, BorderLayout.NORTH);
        wrap.add(south, BorderLayout.CENTER);
        formCard.add(wrap, BorderLayout.CENTER);
        add(formCard, BorderLayout.EAST);

        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) fillForm(); });
        add.addActionListener(e -> FormUtil.perform(status, () -> ctx.users().createUser(
                nameField.getText(), emailField.getText(), (Role) roleBox.getSelectedItem(),
                new String(passwordField.getPassword())), this::refreshAndClear));
        update.addActionListener(e -> {
            User selected = selectedUser();
            if (selected == null) { FormUtil.showError(status, "Select a user in the table first."); return; }
            FormUtil.perform(status, () -> ctx.users().updateUser(selected.getId(), nameField.getText(),
                    emailField.getText(), (Role) roleBox.getSelectedItem(),
                    new String(passwordField.getPassword())), this::reloadKeepMessage);
        });
        delete.addActionListener(e -> {
            User selected = selectedUser();
            if (selected == null) { FormUtil.showError(status, "Select a user in the table first."); return; }
            int answer = JOptionPane.showConfirmDialog(this, "Delete " + selected.getName()
                    + " and all of their time logs?", "Confirm delete", JOptionPane.YES_NO_OPTION);
            if (answer == JOptionPane.YES_OPTION) {
                FormUtil.perform(status, () -> ctx.users().deleteUser(selected.getId(), currentAdmin.getId()),
                        this::refreshAndClear);
            }
        });
        clear.addActionListener(e -> { table.clearSelection(); clearForm(); });
    }

    @Override
    public void refresh() {
        try {
            users = ctx.users().listUsers();
        } catch (DatabaseException e) {
            FormUtil.showError(status, e.getMessage());
            return;
        }
        model.setRowCount(0);
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (User u : users) {
            model.addRow(new Object[]{u.getId(), u.getName(), u.getEmail(), u.getRole(),
                    u.getCreatedAt() == null ? "" : u.getCreatedAt().format(f)});
        }
    }

    private User selectedUser() {
        int row = table.getSelectedRow();
        if (row < 0) return null;
        int id = (Integer) model.getValueAt(table.convertRowIndexToModel(row), 0);
        return users.stream().filter(u -> u.getId() == id).findFirst().orElse(null);
    }

    private void fillForm() {
        User u = selectedUser();
        if (u == null) return;
        nameField.setText(u.getName());
        emailField.setText(u.getEmail());
        roleBox.setSelectedItem(u.getRole());
        passwordField.setText("");
    }

    private void clearForm() {
        nameField.setText("");
        emailField.setText("");
        roleBox.setSelectedItem(Role.USER);
        passwordField.setText("");
    }

    private void refreshAndClear() { refresh(); clearForm(); }

    private void reloadKeepMessage() { refresh(); passwordField.setText(""); }
}
