package com.timetrack.ui;

import com.timetrack.AppContext;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.TimeLog;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Admin tab: choose parameters, then see totals, productivity trends and charts for any user or everyone. */
public class AdminReportPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final FilterBar filter = new FilterBar(true);
    private final ReportView view;
    private final JLabel status = FormUtil.statusLabel();
    private List<TimeLog> lastLogs = new ArrayList<>();

    public AdminReportPanel(AppContext ctx) {
        super(new BorderLayout(0, 12));
        this.ctx = ctx;
        this.view = new ReportView(ctx.reports(), true);
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(14, 14, 14, 14));

        JButton generate = Theme.primaryButton("Generate report");
        JButton export = Theme.secondaryButton("Export CSV");
        filter.addButton(generate);
        filter.addButton(export);
        JPanel top = Theme.card(null);
        top.add(filter, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        add(view, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);

        generate.addActionListener(e -> refresh());
        export.addActionListener(e -> FormUtil.exportCsv(this, status, ctx.reports(), lastLogs));
    }

    @Override
    public void refresh() {
        String error = filter.rangeError();
        if (error != null) { FormUtil.showError(status, error); return; }
        try {
            filter.setUsers(ctx.users().listUsers());
            lastLogs = ctx.logs().search(filter.getUserId(), filter.getFrom(), filter.getTo(), filter.getTask());
        } catch (DatabaseException e) {
            FormUtil.showError(status, e.getMessage());
            return;
        }
        view.show("Time report - " + filter.getUserLabel(), lastLogs, filter.getFrom(), filter.getTo(), ctx.dailyTarget());
        FormUtil.showOk(status, "Report generated from " + lastLogs.size() + " log(s).");
    }
}
