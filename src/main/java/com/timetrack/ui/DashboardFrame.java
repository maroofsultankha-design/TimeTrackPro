package com.timetrack.ui;

import com.timetrack.dao.ProjectDAO;
import com.timetrack.dao.TaskDAO;
import com.timetrack.dao.TimeEntryDAO;
import com.timetrack.db.DBConnection;
import com.timetrack.model.User;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Main window. Header on top, tabs below. The Tracker tab uses GridBagLayout with
 * weighted columns so the three cards grow and shrink together (responsive layout).
 */
public class DashboardFrame extends JFrame {

    public DashboardFrame(User user) {
        super("TimeTrack Pro");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(960, 600));
        setSize(1100, 680);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                DBConnection.close();
                dispose();
                System.exit(0);
            }
        });

        TimeEntryDAO entryDAO = new TimeEntryDAO();
        ReportPanel reportPanel = new ReportPanel(entryDAO, user.getId());
        TimerPanel timerPanel = new TimerPanel(entryDAO, reportPanel::refresh);
        TaskPanel taskPanel = new TaskPanel(new TaskDAO(), timerPanel::setTask);
        ProjectPanel projectPanel = new ProjectPanel(new ProjectDAO(), user.getId(), project -> {
            taskPanel.setProject(project);
            timerPanel.setTask(null);
        });

        JPanel tracker = new JPanel(new GridBagLayout());
        tracker.setBackground(Theme.BG);
        tracker.setBorder(new EmptyBorder(16, 16, 16, 16));
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH; c.weighty = 1; c.gridy = 0; c.insets = new Insets(0, 8, 0, 8);
        c.gridx = 0; c.weightx = 0.28; tracker.add(projectPanel, c);
        c.gridx = 1; c.weightx = 0.34; tracker.add(taskPanel, c);
        c.gridx = 2; c.weightx = 0.38; tracker.add(timerPanel, c);

        JPanel reports = new JPanel(new BorderLayout());
        reports.setBackground(Theme.BG);
        reports.setBorder(new EmptyBorder(16, 16, 16, 16));
        reports.add(reportPanel, BorderLayout.CENTER);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.HEADING);
        tabs.addTab("Tracker", tracker);
        tabs.addTab("Reports", reports);
        tabs.addChangeListener(e -> { if (tabs.getSelectedIndex() == 1) reportPanel.refresh(); });

        setLayout(new BorderLayout());
        add(buildHeader(user), BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildHeader(User user) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.INK);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel title = new JLabel("TimeTrack Pro");
        title.setFont(Theme.TITLE);
        title.setForeground(Color.WHITE);
        JLabel who = new JLabel("Signed in as " + user.getName() + "   ");
        who.setFont(Theme.BODY);
        who.setForeground(new Color(0xCADCDC));
        JButton logout = Theme.secondaryButton("Log out");
        logout.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        right.add(who);
        right.add(logout);
        header.add(title, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }
}
