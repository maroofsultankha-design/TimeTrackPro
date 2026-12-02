package com.timetrack.ui;

import com.timetrack.AppContext;
import com.timetrack.model.User;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Shared frame of both dashboards: header bar (title, signed-in user, log out) and a tabbed body.
 * Subclasses only decide which tabs exist (inheritance + polymorphism).
 */
public abstract class BaseDashboard extends JFrame {
    protected final AppContext ctx;
    protected final User user;
    private final JTabbedPane tabs = new JTabbedPane();

    protected BaseDashboard(AppContext ctx, User user, String heading) {
        super("TimeTrack Pro - " + heading);
        this.ctx = ctx;
        this.user = user;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(Theme.BG);
        setLayout(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.INK);
        header.setBorder(new EmptyBorder(10, 16, 10, 16));
        JLabel title = new JLabel("TimeTrack Pro   |   " + heading);
        title.setFont(Theme.HEADING);
        title.setForeground(Color.WHITE);
        JLabel who = new JLabel(user.getName() + " (" + user.getRole() + ")   ");
        who.setFont(Theme.BODY);
        who.setForeground(new Color(0xB9D3D0));
        JButton logout = Theme.secondaryButton("Log out");
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);
        right.add(who);
        right.add(logout);
        header.add(title, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        tabs.setFont(Theme.HEADING);
        add(tabs, BorderLayout.CENTER);
        tabs.addChangeListener(e -> {                      // reload data when a tab is opened
            Component selected = tabs.getSelectedComponent();
            if (selected instanceof Refreshable) ((Refreshable) selected).refresh();
        });
        logout.addActionListener(e -> {
            dispose();
            new LoginFrame(ctx).setVisible(true);
        });

        setMinimumSize(new Dimension(980, 640));
        setSize(1120, 720);
        setLocationRelativeTo(null);
    }

    /** Called by subclasses to register a tab. */
    protected void addTab(String title, JComponent content) { tabs.addTab(title, content); }

    /** Selects a tab (also refreshes it). */
    public void selectTab(int index) {
        tabs.setSelectedIndex(index);
        Component selected = tabs.getSelectedComponent();
        if (selected instanceof Refreshable) ((Refreshable) selected).refresh();
    }
}
