package com.timetrack.ui;

import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.ValidationException;
import com.timetrack.model.TimeLog;
import com.timetrack.service.ReportService;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Small helpers shared by all forms: date/time spinners, status messages, table models. */
public final class FormUtil {
    private FormUtil() { }

    /** An action that returns a confirmation message or throws a user-facing exception. */
    @FunctionalInterface
    public interface Action {
        String run() throws ValidationException, DatabaseException;
    }

    /** Runs the action; shows the confirmation (green) or the error (red) in the status label. */
    public static boolean perform(JLabel status, Action action, Runnable onSuccess) {
        try {
            showOk(status, action.run());
            if (onSuccess != null) onSuccess.run();
            return true;
        } catch (ValidationException | DatabaseException e) {
            showError(status, e.getMessage());
            return false;
        }
    }

    public static JLabel statusLabel() {
        JLabel l = new JLabel(" ");
        l.setFont(Theme.BODY);
        return l;
    }

    public static void showOk(JLabel l, String text) {
        l.setForeground(Theme.OK);
        l.setText("<html>" + escape(text) + "</html>");
    }

    public static void showError(JLabel l, String text) {
        l.setForeground(Theme.DANGER);
        l.setText("<html>" + escape(text) + "</html>");
    }

    private static String escape(String s) { return s.replace("&", "&amp;").replace("<", "&lt;"); }

    public static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.BODY);
        l.setForeground(Theme.MUTED);
        return l;
    }

    public static JTextField textField(int columns) {
        JTextField f = new JTextField(columns);
        f.setFont(Theme.BODY);
        f.setPreferredSize(new Dimension(f.getPreferredSize().width, 30));
        return f;
    }

    // ---------- date / time spinners ----------
    public static JSpinner dateSpinner(LocalDate value) {
        JSpinner s = new JSpinner(new SpinnerDateModel(toDate(value.atStartOfDay()), null, null, Calendar.DAY_OF_MONTH));
        s.setEditor(new JSpinner.DateEditor(s, "yyyy-MM-dd"));
        return style(s);
    }

    public static JSpinner timeSpinner(LocalTime value) {
        JSpinner s = new JSpinner(new SpinnerDateModel(toDate(LocalDate.now().atTime(value)), null, null, Calendar.MINUTE));
        s.setEditor(new JSpinner.DateEditor(s, "HH:mm"));
        return style(s);
    }

    public static JSpinner numberSpinner(double value, double min, double max, double step) {
        return style(new JSpinner(new SpinnerNumberModel(value, min, max, step)));
    }

    private static JSpinner style(JSpinner s) {
        s.setFont(Theme.BODY);
        s.setPreferredSize(new Dimension(s.getPreferredSize().width, 30));
        return s;
    }

    public static LocalDate getDate(JSpinner s) {
        return ((Date) s.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public static LocalTime getTime(JSpinner s) {
        return ((Date) s.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalTime().withSecond(0).withNano(0);
    }

    public static void setDate(JSpinner s, LocalDate d) { s.setValue(toDate(d.atStartOfDay())); }

    public static void setTime(JSpinner s, LocalTime t) { s.setValue(toDate(LocalDate.now().atTime(t))); }

    private static Date toDate(java.time.LocalDateTime dt) { return Date.from(dt.atZone(ZoneId.systemDefault()).toInstant()); }

    // ---------- layout / table helpers ----------
    /** Adds "label : component" as one row of a GridBagLayout form. */
    public static void addRow(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row; c.insets = new Insets(5, 0, 5, 10); c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.weightx = 0;
        form.add(label(label), c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(5, 0, 5, 0);
        form.add(field, c);
    }

    /** Table model whose cells cannot be edited by typing. */
    public static DefaultTableModel tableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    public static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        return sp;
    }

    /** Asks for a file name and writes the logs as CSV; reports the result in the status label. */
    public static void exportCsv(Component parent, JLabel status, ReportService reports, List<TimeLog> logs) {
        if (logs.isEmpty()) { showError(status, "Generate a report with at least one log first."); return; }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("time-report.csv"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;
        try {
            reports.exportCsv(logs, chooser.getSelectedFile().toPath());
            showOk(status, "Report exported to " + chooser.getSelectedFile().getName() + ".");
        } catch (IOException e) {
            showError(status, "Could not write the file: " + e.getMessage());
        }
    }
}
