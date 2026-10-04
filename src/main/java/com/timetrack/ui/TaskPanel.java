package com.timetrack.ui;

import com.timetrack.dao.TaskDAO;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.Project;
import com.timetrack.model.Task;
import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;

/** Middle card: tasks of the selected project. */
public class TaskPanel extends JPanel {
    private final TaskDAO dao;
    private final DefaultListModel<Task> model = new DefaultListModel<>();
    private final JList<Task> list = new JList<>(model);
    private Project project;

    public TaskPanel(TaskDAO dao, Consumer<Task> onSelect) {
        super(new BorderLayout());
        this.dao = dao;
        setOpaque(false);

        JPanel card = Theme.card("Tasks");
        Theme.styleList(list);
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) onSelect.accept(list.getSelectedValue());
        });
        card.add(new JScrollPane(list), BorderLayout.CENTER);

        JButton add = Theme.primaryButton("Add");
        add.addActionListener(e -> addTask());
        JButton done = Theme.secondaryButton("Done");
        done.addActionListener(e -> markDone());
        JButton del = Theme.dangerButton("Delete");
        del.addActionListener(e -> deleteTask());
        JPanel buttons = new JPanel(new GridLayout(1, 3, 8, 0));
        buttons.setOpaque(false);
        buttons.add(add);
        buttons.add(done);
        buttons.add(del);
        card.add(buttons, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
    }

    /** Shows the tasks of the given project (null clears the list). */
    public void setProject(Project p) {
        this.project = p;
        reload();
    }

    private void reload() {
        model.clear();
        if (project == null) return;
        try {
            for (Task t : dao.findByProject(project.getId())) model.addElement(t);
        } catch (DatabaseException ex) {
            error(ex);
        }
    }

    private void addTask() {
        if (project == null) {
            JOptionPane.showMessageDialog(this, "Select a project first.");
            return;
        }
        String title = JOptionPane.showInputDialog(this, "Task title:", "New task", JOptionPane.PLAIN_MESSAGE);
        if (title == null || title.trim().isEmpty()) return;
        try {
            dao.add(new Task(0, project.getId(), title.trim(), Task.Status.OPEN));
            reload();
        } catch (DatabaseException ex) {
            error(ex);
        }
    }

    private void markDone() {
        Task t = list.getSelectedValue();
        if (t == null) return;
        try {
            t.setStatus(Task.Status.DONE);
            dao.update(t);
            reload();
        } catch (DatabaseException ex) {
            error(ex);
        }
    }

    private void deleteTask() {
        Task t = list.getSelectedValue();
        if (t == null) return;
        try {
            dao.delete(t.getId());
            reload();
        } catch (DatabaseException ex) {
            error(ex);
        }
    }

    private void error(DatabaseException ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Database error", JOptionPane.ERROR_MESSAGE);
    }
}
