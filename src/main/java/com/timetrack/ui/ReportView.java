package com.timetrack.ui;

import com.timetrack.model.TimeLog;
import com.timetrack.service.ReportService;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;

/**
 * Reusable results area: four headline numbers, two charts and (optionally) a detailed text report.
 * Used by the admin report, the productivity tab and the personal report.
 */
public class ReportView extends JPanel {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM");

    private final ReportService reports;
    private final JLabel totalHours = bigNumber(), daysWorked = bigNumber(), avgPerDay = bigNumber(), productivity = bigNumber();
    private final BarChartPanel barChart = new BarChartPanel();
    private final PieChartPanel pieChart = new PieChartPanel();
    private final JTextArea detail = new JTextArea();

    public ReportView(ReportService reports, boolean showDetail) {
        super(new BorderLayout(0, 12));
        this.reports = reports;
        setOpaque(false);

        JPanel stats = new JPanel(new GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        stats.add(statCard("Total hours", totalHours));
        stats.add(statCard("Days worked", daysWorked));
        stats.add(statCard("Average per day", avgPerDay));
        stats.add(statCard("Productivity", productivity));
        add(stats, BorderLayout.NORTH);

        JPanel charts = new JPanel(new GridBagLayout());            // 60 % bar chart / 40 % pie chart
        charts.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH; c.weighty = 1;
        c.gridx = 0; c.weightx = 0.6; c.insets = new Insets(0, 0, 0, 6);
        charts.add(chartCard(barChart), c);
        c.gridx = 1; c.weightx = 0.4; c.insets = new Insets(0, 6, 0, 0);
        charts.add(chartCard(pieChart), c);

        if (showDetail) {
            detail.setEditable(false);
            detail.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
            detail.setMargin(new Insets(10, 12, 10, 12));
            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Charts", charts);
            tabs.addTab("Detailed report", FormUtil.scroll(detail));
            add(tabs, BorderLayout.CENTER);
        } else {
            add(charts, BorderLayout.CENTER);
        }
    }

    /** Recomputes everything for the given logs. */
    public void show(String title, List<TimeLog> logs, LocalDate from, LocalDate to, double dailyTarget) {
        ReportService.Summary s = reports.summarize(logs, dailyTarget);
        totalHours.setText(String.format("%.1f h", s.totalHours));
        daysWorked.setText(String.valueOf(s.daysWorked));
        avgPerDay.setText(String.format("%.1f h", s.avgHoursPerDay));
        productivity.setText(String.format("%.0f%%", s.productivityPercent));
        productivity.setForeground(s.productivityPercent >= 90 ? Theme.OK : s.productivityPercent >= 60 ? Theme.TEAL : Theme.DANGER);

        Map<String, Double> daily = new LinkedHashMap<>();
        reports.hoursByDate(logs, from, to).forEach((d, h) -> daily.put(d.format(DAY), h));
        boolean team = logs.stream().map(TimeLog::getUserId).distinct().count() > 1;
        // a per-person target line makes no sense on a chart that adds several people together
        barChart.setData(team ? "Team hours per day" : "Hours per day", daily, team ? -1 : dailyTarget);
        pieChart.setData("Hours by task", reports.hoursByTask(logs));
        detail.setText(reports.buildTextReport(title, from, to, logs, dailyTarget));
        detail.setCaretPosition(0);
    }

    private static JLabel bigNumber() {
        JLabel l = new JLabel("-");
        l.setFont(Theme.BIG_NUMBER);
        l.setForeground(Theme.INK);
        return l;
    }

    private static JPanel statCard(String caption, JLabel value) {
        JPanel p = Theme.card(null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel cap = FormUtil.label(caption);
        cap.setAlignmentX(LEFT_ALIGNMENT);
        value.setAlignmentX(LEFT_ALIGNMENT);
        p.add(cap);
        p.add(Box.createVerticalStrut(4));
        p.add(value);
        return p;
    }

    private static JPanel chartCard(JComponent chart) {
        JPanel p = Theme.card(null);
        p.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        p.add(chart, BorderLayout.CENTER);
        return p;
    }
}
