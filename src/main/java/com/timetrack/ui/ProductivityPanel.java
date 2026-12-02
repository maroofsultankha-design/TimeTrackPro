package com.timetrack.ui;

import com.timetrack.AppContext;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.TimeLog;
import com.timetrack.model.User;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** User tab: productivity metrics and graphs for the last 7, 30 or 90 days. */
public class ProductivityPanel extends JPanel implements Refreshable {
    private static final String[] PERIODS = {"Last 7 days", "Last 30 days", "Last 90 days"};
    private static final int[] DAYS = {7, 30, 90};

    private final AppContext ctx;
    private final User user;
    private final JComboBox<String> period = new JComboBox<>(PERIODS);
    private final ReportView view;
    private final JLabel status = FormUtil.statusLabel();

    public ProductivityPanel(AppContext ctx, User user) {
        super(new BorderLayout(0, 12));
        this.ctx = ctx;
        this.user = user;
        this.view = new ReportView(ctx.reports(), false);
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(14, 14, 14, 14));

        period.setFont(Theme.BODY);
        period.setSelectedIndex(1);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setOpaque(false);
        bar.add(FormUtil.label("Period"));
        bar.add(period);
        bar.add(FormUtil.label("Productivity = average daily hours compared with the daily target."));
        JPanel top = Theme.card(null);
        top.add(bar, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        add(view, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        period.addActionListener(e -> refresh());
    }

    @Override
    public void refresh() {
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(DAYS[period.getSelectedIndex()] - 1L);
        try {
            List<TimeLog> logs = ctx.logs().search(user.getId(), from, to, null);
            view.show("Productivity", logs, from, to, ctx.dailyTarget());
            status.setText(" ");
        } catch (DatabaseException e) {
            FormUtil.showError(status, e.getMessage());
        }
    }
}
