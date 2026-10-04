package com.timetrack.ui;

import com.timetrack.dao.TimeEntryDAO;
import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.InvalidTimerStateException;
import com.timetrack.model.Task;
import com.timetrack.model.TimeEntry;
import com.timetrack.service.TimerService;
import com.timetrack.util.TimeUtil;
import java.awt.*;
import javax.swing.*;

/** Right card: big clock with Start / Pause / Stop. The clock is updated by the timer thread. */
public class TimerPanel extends JPanel {
    private final TimerService timer;
    private final Runnable onSessionSaved;
    private final JLabel taskLabel = new JLabel("Select a task to begin", SwingConstants.CENTER);
    private final JLabel clock = new JLabel("00:00:00", SwingConstants.CENTER);
    private final JLabel status = new JLabel(" ", SwingConstants.CENTER);
    private final JButton startBtn = Theme.accentButton("Start");
    private final JButton pauseBtn = Theme.secondaryButton("Pause");
    private final JButton stopBtn = Theme.dangerButton("Stop");
    private Task selectedTask;
    private String runningTaskName = "";

    public TimerPanel(TimeEntryDAO dao, Runnable onSessionSaved) {
        super(new BorderLayout());
        this.onSessionSaved = onSessionSaved;
        // The listener runs on the timer thread, so hop to the Swing thread before touching the UI.
        this.timer = new TimerService(dao, secs ->
                SwingUtilities.invokeLater(() -> clock.setText(TimeUtil.formatHMS(secs))));
        setOpaque(false);

        JPanel card = Theme.card("Timer");
        taskLabel.setFont(Theme.HEADING);
        taskLabel.setForeground(Theme.TEXT);
        clock.setFont(Theme.TIMER);
        clock.setForeground(Theme.INK);
        status.setFont(Theme.BODY);
        status.setForeground(Theme.MUTED);

        JPanel centre = new JPanel(new GridBagLayout());   // keeps the clock centred when resized
        centre.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(4, 0, 4, 0);
        c.gridy = 0; centre.add(taskLabel, c);
        c.gridy = 1; centre.add(clock, c);
        c.gridy = 2; centre.add(status, c);
        card.add(centre, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new GridLayout(1, 3, 8, 0));
        buttons.setOpaque(false);
        buttons.add(startBtn);
        buttons.add(pauseBtn);
        buttons.add(stopBtn);
        card.add(buttons, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        startBtn.addActionListener(e -> start());
        pauseBtn.addActionListener(e -> togglePause());
        stopBtn.addActionListener(e -> stop());
        refreshButtons();
    }

    /** Called when the user picks another task in the task list. */
    public void setTask(Task task) {
        this.selectedTask = task;
        if (timer.getState() == TimerService.State.IDLE)
            taskLabel.setText(task == null ? "Select a task to begin" : task.getName());
        refreshButtons();
    }

    private void start() {
        if (selectedTask == null) return;
        try {
            timer.start(selectedTask.getId());
            runningTaskName = selectedTask.getName();
            taskLabel.setText(runningTaskName);
            status.setText("Running...");
        } catch (InvalidTimerStateException ex) {
            status.setText(ex.getMessage());
        }
        refreshButtons();
    }

    private void togglePause() {
        try {
            if (timer.getState() == TimerService.State.RUNNING) {
                timer.pause();
                status.setText("Paused");
            } else {
                timer.resume();
                status.setText("Running...");
            }
        } catch (InvalidTimerStateException ex) {
            status.setText(ex.getMessage());
        }
        refreshButtons();
    }

    private void stop() {
        try {
            TimeEntry saved = timer.stop();
            clock.setText("00:00:00");
            status.setText("Saved " + TimeUtil.formatHMS(saved.getDurationSeconds()) + " for " + runningTaskName);
            taskLabel.setText(selectedTask == null ? "Select a task to begin" : selectedTask.getName());
            onSessionSaved.run();
        } catch (DatabaseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage() + "\nThe timer is still active - try Stop again.",
                    "Could not save", JOptionPane.ERROR_MESSAGE);
        } catch (InvalidTimerStateException ex) {
            status.setText(ex.getMessage());
        }
        refreshButtons();
    }

    private void refreshButtons() {
        TimerService.State s = timer.getState();
        startBtn.setEnabled(s == TimerService.State.IDLE && selectedTask != null
                && selectedTask.getStatus() == Task.Status.OPEN);
        pauseBtn.setEnabled(s != TimerService.State.IDLE);
        pauseBtn.setText(s == TimerService.State.PAUSED ? "Resume" : "Pause");
        stopBtn.setEnabled(s != TimerService.State.IDLE);
    }
}
