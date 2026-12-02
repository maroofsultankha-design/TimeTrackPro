package com.timetrack.ui;

import com.timetrack.AppContext;
import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.ValidationException;
import com.timetrack.model.TimeLog;
import com.timetrack.model.User;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/** Admin tab: review every user's time logs, add missing ones, adjust or delete wrong ones. */
public class AdminLogsPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final FilterBar filter = new FilterBar(true);
    private final DefaultTableModel model = FormUtil.tableModel("ID", "Date", "User", "Task", "Start", "End", "Hours");
    private final JTable table = new JTable(model);
    private final JLabel summary = FormUtil.label(" ");
    private final JLabel status = FormUtil.statusLabel();
    private List<TimeLog> logs = new ArrayList<>();
    private List<User> users = new ArrayList<>();

    public AdminLogsPanel(AppContext ctx) {
        super(new BorderLayout(0, 12));
        this.ctx = ctx;
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(14, 14, 14, 14));

        JButton search = Theme.primaryButton("Search");
        filter.addButton(search);
        JPanel top = Theme.card(null);
        top.add(filter, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        Theme.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        JPanel center = Theme.card("Time logs");
        center.add(FormUtil.scroll(table), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JButton add = Theme.primaryButton("Add log");
        JButton edit = Theme.secondaryButton("Edit selected");
        JButton delete = Theme.dangerButton("Delete selected");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(add); buttons.add(edit); buttons.add(delete);
        JPanel south = new JPanel(new BorderLayout(0, 6));
        south.setOpaque(false);
        JPanel line = new JPanel(new BorderLayout());
        line.setOpaque(false);
        line.add(buttons, BorderLayout.WEST);
        line.add(summary, BorderLayout.EAST);
        south.add(line, BorderLayout.NORTH);
        south.add(status, BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);

        search.addActionListener(e -> refresh());
        add.addActionListener(e -> showEditor(null));
        edit.addActionListener(e -> {
            TimeLog selected = selectedLog();
            if (selected == null) FormUtil.showError(status, "Select a log in the table first."); else showEditor(selected);
        });
        delete.addActionListener(e -> {
            TimeLog selected = selectedLog();
            if (selected == null) { FormUtil.showError(status, "Select a log in the table first."); return; }
            if (JOptionPane.showConfirmDialog(this, "Delete this log?\n" + selected.getSummary(),
                    "Confirm delete", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                FormUtil.perform(status, () -> ctx.logs().deleteLog(selected.getId()), this::refresh);
            }
        });
    }

    @Override
    public void refresh() {
        String error = filter.rangeError();
        if (error != null) { FormUtil.showError(status, error); return; }
        try {
            users = ctx.users().listUsers();
            filter.setUsers(users);
            logs = ctx.logs().search(filter.getUserId(), filter.getFrom(), filter.getTo(), filter.getTask());
        } catch (DatabaseException e) {
            FormUtil.showError(status, e.getMessage());
            return;
        }
        model.setRowCount(0);
        double total = 0;
        for (TimeLog l : logs) {
            model.addRow(new Object[]{l.getId(), l.getLogDate(), l.getUserName(), l.getTask(),
                    l.getStartTime(), l.getEndTime(), String.format("%.2f", l.getHours())});
            total += l.getHours();
        }
        summary.setText(String.format("%d logs  |  %.2f hours in total", logs.size(), total));
    }

    private TimeLog selectedLog() {
        int row = table.getSelectedRow();
        if (row < 0) return null;
        int id = (Integer) model.getValueAt(table.convertRowIndexToModel(row), 0);
        return logs.stream().filter(l -> l.getId() == id).findFirst().orElse(null);
    }

    /** Dialog for adding (existing == null) or adjusting a log; stays open until the input is valid. */
    private void showEditor(TimeLog existing) {
        if (users.isEmpty()) { FormUtil.showError(status, "There are no users yet."); return; }
        JComboBox<User> userBox = new JComboBox<>(users.toArray(new User[0]));
        userBox.setFont(Theme.BODY);
        JSpinner date = FormUtil.dateSpinner(existing == null ? LocalDate.now() : existing.getLogDate());
        JSpinner start = FormUtil.timeSpinner(existing == null ? LocalTime.of(9, 0) : existing.getStartTime());
        JSpinner end = FormUtil.timeSpinner(existing == null ? LocalTime.of(10, 0) : existing.getEndTime());
        JTextField task = FormUtil.textField(24);
        if (existing != null) {
            task.setText(existing.getTask());
            users.stream().filter(u -> u.getId() == existing.getUserId()).findFirst().ifPresent(userBox::setSelectedItem);
        }
        JPanel form = new JPanel(new GridBagLayout());
        FormUtil.addRow(form, 0, "User", userBox);
        FormUtil.addRow(form, 1, "Date", date);
        FormUtil.addRow(form, 2, "Start", start);
        FormUtil.addRow(form, 3, "End", end);
        FormUtil.addRow(form, 4, "Task", task);

        while (JOptionPane.showConfirmDialog(this, form, existing == null ? "Add time log" : "Adjust time log",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                int userId = ((User) userBox.getSelectedItem()).getId();
                String message = existing == null
                        ? ctx.logs().addLog(userId, FormUtil.getDate(date), FormUtil.getTime(start), FormUtil.getTime(end), task.getText())
                        : ctx.logs().updateLog(existing.getId(), userId, FormUtil.getDate(date), FormUtil.getTime(start), FormUtil.getTime(end), task.getText());
                FormUtil.showOk(status, message);
                refresh();
                return;
            } catch (ValidationException | DatabaseException e) {
                JOptionPane.showMessageDialog(this, e.getMessage(), "Please check the input", JOptionPane.WARNING_MESSAGE);
            }
        }
    }
}
