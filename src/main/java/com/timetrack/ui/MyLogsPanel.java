package com.timetrack.ui;

import com.timetrack.AppContext;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.TimeLog;
import com.timetrack.model.User;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/** User tab: read-only list of the user's own logs, filtered by date range and task. */
public class MyLogsPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final User user;
    private final FilterBar filter = new FilterBar(false);
    private final DefaultTableModel model = FormUtil.tableModel("Date", "Task", "Start", "End", "Hours");
    private final JLabel summary = FormUtil.label(" ");
    private final JLabel status = FormUtil.statusLabel();

    public MyLogsPanel(AppContext ctx, User user) {
        super(new BorderLayout(0, 12));
        this.ctx = ctx;
        this.user = user;
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(14, 14, 14, 14));

        JButton search = Theme.primaryButton("Search");
        filter.addButton(search);
        JPanel top = Theme.card(null);
        top.add(filter, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JTable table = new JTable(model);
        Theme.styleTable(table);
        JPanel center = Theme.card("My time logs");
        center.add(FormUtil.scroll(table), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(status, BorderLayout.CENTER);
        south.add(summary, BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);
        search.addActionListener(e -> refresh());
    }

    @Override
    public void refresh() {
        String error = filter.rangeError();
        if (error != null) { FormUtil.showError(status, error); return; }
        try {
            List<TimeLog> logs = ctx.logs().search(user.getId(), filter.getFrom(), filter.getTo(), filter.getTask());
            model.setRowCount(0);
            double total = 0;
            for (TimeLog l : logs) {
                model.addRow(new Object[]{l.getLogDate(), l.getTask(), l.getStartTime(), l.getEndTime(),
                        String.format("%.2f", l.getHours())});
                total += l.getHours();
            }
            summary.setText(String.format("%d logs  |  %.2f hours", logs.size(), total));
            status.setText(" ");
        } catch (DatabaseException e) {
            FormUtil.showError(status, e.getMessage());
        }
    }
}
