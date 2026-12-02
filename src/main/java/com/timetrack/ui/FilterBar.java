package com.timetrack.ui;

import com.timetrack.model.Role;
import com.timetrack.model.User;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;

/** Reusable search row: optional user, date range and task text, followed by action buttons. */
public class FilterBar extends JPanel {
    private static final User ALL_USERS = new User(0, "All users", "", null, Role.USER);

    private final JComboBox<User> userBox = new JComboBox<>();
    private final JSpinner from = FormUtil.dateSpinner(LocalDate.now().minusDays(29));
    private final JSpinner to = FormUtil.dateSpinner(LocalDate.now());
    private final JTextField task = FormUtil.textField(12);

    public FilterBar(boolean withUserFilter) {
        super(new FlowLayout(FlowLayout.LEFT, 8, 4));
        setOpaque(false);
        userBox.setFont(Theme.BODY);
        userBox.addItem(ALL_USERS);
        if (withUserFilter) { add(FormUtil.label("User")); add(userBox); }
        add(FormUtil.label("From")); add(from);
        add(FormUtil.label("To")); add(to);
        add(FormUtil.label("Task contains")); add(task);
    }

    public void addButton(JButton button) { add(button); }

    /** Fills the user drop-down (keeps the "All users" entry first and the selection if possible). */
    public void setUsers(List<User> users) {
        Object selected = userBox.getSelectedItem();
        userBox.removeAllItems();
        userBox.addItem(ALL_USERS);
        users.forEach(userBox::addItem);
        if (selected != null) userBox.setSelectedItem(selected);
    }

    /** @return chosen user id, or null for "All users" */
    public Integer getUserId() {
        User u = (User) userBox.getSelectedItem();
        return (u == null || u == ALL_USERS) ? null : u.getId();
    }

    public String getUserLabel() {
        User u = (User) userBox.getSelectedItem();
        return u == null ? "All users" : u.getName();
    }

    public LocalDate getFrom() { return FormUtil.getDate(from); }
    public LocalDate getTo() { return FormUtil.getDate(to); }
    public String getTask() { return task.getText(); }

    /** @return an error message when the range is invalid, otherwise null */
    public String rangeError() {
        return getFrom().isAfter(getTo()) ? "The 'From' date must not be after the 'To' date." : null;
    }
}
