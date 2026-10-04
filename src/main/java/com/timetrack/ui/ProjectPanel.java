package com.timetrack.ui;

import com.timetrack.dao.ProjectDAO;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.Project;
import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;

/** Left card: the user's projects with add / delete. */
public class ProjectPanel extends JPanel {
    private final ProjectDAO dao;
    private final int userId;
    private final DefaultListModel<Project> model = new DefaultListModel<>();
    private final JList<Project> list = new JList<>(model);
    private final Consumer<Project> onSelect;

    public ProjectPanel(ProjectDAO dao, int userId, Consumer<Project> onSelect) {
        super(new BorderLayout());
        this.dao = dao;
        this.userId = userId;
        this.onSelect = onSelect;
        setOpaque(false);

        JPanel card = Theme.card("Projects");
        Theme.styleList(list);
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) onSelect.accept(list.getSelectedValue());
        });
        card.add(new JScrollPane(list), BorderLayout.CENTER);

        JButton add = Theme.primaryButton("Add");
        add.addActionListener(e -> addProject());
        JButton del = Theme.dangerButton("Delete");
        del.addActionListener(e -> deleteProject());
        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        buttons.setOpaque(false);
        buttons.add(add);
        buttons.add(del);
        card.add(buttons, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
        reload();
    }

    /** Re-reads the projects from the database. */
    public void reload() {
        try {
            model.clear();
            for (Project p : dao.findByUser(userId)) model.addElement(p);
        } catch (DatabaseException ex) {
            error(ex);
        }
    }

    private void addProject() {
        String name = JOptionPane.showInputDialog(this, "Project name:", "New project", JOptionPane.PLAIN_MESSAGE);
        if (name == null || name.trim().isEmpty()) return;
        try {
            dao.add(new Project(0, userId, name.trim(), ""));
            reload();
        } catch (DatabaseException ex) {
            error(ex);
        }
    }

    private void deleteProject() {
        Project p = list.getSelectedValue();
        if (p == null) return;
        int ok = JOptionPane.showConfirmDialog(this,
                "Delete \"" + p.getName() + "\" with all its tasks and sessions?",
                "Confirm delete", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        try {
            dao.delete(p.getId());
            reload();
            onSelect.accept(null);
        } catch (DatabaseException ex) {
            error(ex);
        }
    }

    private void error(DatabaseException ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Database error", JOptionPane.ERROR_MESSAGE);
    }
}
