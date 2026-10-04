package com.timetrack.ui;

import com.timetrack.dao.TimeEntryDAO;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.TimeEntry;
import com.timetrack.service.ReportService;
import com.timetrack.util.TimeUtil;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Reports tab: totals (daily / weekly / per project) above the full session history. */
public class ReportPanel extends JPanel {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    private final TimeEntryDAO dao;
    private final int userId;
    private final ReportService reports = new ReportService();
    private final JComboBox<String> viewBox = new JComboBox<>(new String[] {"Daily totals", "Weekly totals", "By project"});
    private final JLabel grandTotal = new JLabel("Total: 00:00:00");
    private final DefaultTableModel summaryModel = readOnlyModel("Period / Project", "Time tracked");
    private final DefaultTableModel historyModel =
            readOnlyModel("Project", "Task", "Started", "Ended", "Duration");

    public ReportPanel(TimeEntryDAO dao, int userId) {
        super(new BorderLayout(0, 12));
        this.dao = dao;
        this.userId = userId;
        setBackground(Theme.BG);

        JPanel summaryCard = Theme.card("Summary");
        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);
        viewBox.setFont(Theme.BODY);
        viewBox.addActionListener(e -> refresh());
        grandTotal.setFont(Theme.HEADING);
        grandTotal.setForeground(Theme.TEAL);
        JButton refresh = Theme.secondaryButton("Refresh");
        refresh.addActionListener(e -> refresh());
        top.add(viewBox, BorderLayout.WEST);
        top.add(grandTotal, BorderLayout.CENTER);
        top.add(refresh, BorderLayout.EAST);

        JTable summaryTable = new JTable(summaryModel);
        Theme.styleTable(summaryTable);
        JPanel summaryBody = new JPanel(new BorderLayout(0, 8));
        summaryBody.setOpaque(false);
        summaryBody.add(top, BorderLayout.NORTH);
        summaryBody.add(new JScrollPane(summaryTable), BorderLayout.CENTER);
        summaryCard.add(summaryBody, BorderLayout.CENTER);

        JPanel historyCard = Theme.card("Session history");
        JTable historyTable = new JTable(historyModel);
        Theme.styleTable(historyTable);
        historyCard.add(new JScrollPane(historyTable), BorderLayout.CENTER);

        // The split pane lets the user resize both areas; both stay usable on small windows.
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, summaryCard, historyCard);
        split.setResizeWeight(0.4);
        split.setBorder(null);
        split.setOpaque(false);
        add(split, BorderLayout.CENTER);
        refresh();
    }

    /** Reloads sessions from the database and rebuilds both tables. */
    public void refresh() {
        try {
            List<TimeEntry> entries = dao.findByUser(userId);
            grandTotal.setText("Total: " + TimeUtil.formatHMS(reports.grandTotal(entries)));
            fillSummary(entries);
            historyModel.setRowCount(0);
            for (TimeEntry e : entries) {
                historyModel.addRow(new Object[] {
                        e.getProjectName(), e.getTaskTitle(),
                        e.getStartTime().format(STAMP),
                        e.getEndTime() == null ? "-" : e.getEndTime().format(STAMP),
                        TimeUtil.formatHMS(e.getDurationSeconds())});
            }
        } catch (DatabaseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Database error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void fillSummary(List<TimeEntry> entries) {
        summaryModel.setRowCount(0);
        Map<?, Long> totals;
        switch (viewBox.getSelectedIndex()) {
            case 0:  totals = reports.dailyTotals(entries); break;
            case 1:  totals = reports.weeklyTotals(entries); break;
            default: totals = reports.totalsByProject(entries);
        }
        for (Map.Entry<?, Long> en : totals.entrySet())
            summaryModel.addRow(new Object[] {en.getKey(), TimeUtil.formatHMS(en.getValue())});
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
    }
}
