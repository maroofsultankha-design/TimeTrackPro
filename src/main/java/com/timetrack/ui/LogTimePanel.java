package com.timetrack.ui;

import com.timetrack.AppContext;
import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.InvalidTimerStateException;
import com.timetrack.model.TimeLog;
import com.timetrack.model.User;
import com.timetrack.service.TimerService;
import com.timetrack.util.TimeUtil;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** User tab: log hours by hand (form) or with the live timer, plus today's progress towards the target. */
public class LogTimePanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final User user;

    // manual entry
    private final JSpinner date = FormUtil.dateSpinner(LocalDate.now());
    private final JSpinner start = FormUtil.timeSpinner(LocalTime.of(9, 0));
    private final JSpinner end = FormUtil.timeSpinner(LocalTime.of(10, 0));
    private final JTextField task = FormUtil.textField(20);
    private final JLabel formStatus = FormUtil.statusLabel();
    private final JProgressBar todayBar = new JProgressBar(0, 100);

    // live timer
    private final JTextField timerTask = FormUtil.textField(20);
    private final JLabel clock = new JLabel("00:00:00", SwingConstants.CENTER);
    private final JLabel timerStatus = FormUtil.statusLabel();
    private final JButton startBtn = Theme.accentButton("Start");
    private final JButton pauseBtn = Theme.secondaryButton("Pause");
    private final JButton stopBtn = Theme.primaryButton("Stop & save");
    private final JButton discardBtn = Theme.dangerButton("Discard");
    private final TimerService timer;

    public LogTimePanel(AppContext ctx, User user) {
        super(new GridBagLayout());                       // two cards that share the width
        this.ctx = ctx;
        this.user = user;
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(14, 14, 14, 14));
        // the timer thread reports to the UI thread through invokeLater
        this.timer = new TimerService(ctx.logs(), user.getId(),
                seconds -> SwingUtilities.invokeLater(() -> clock.setText(TimeUtil.formatHMS(seconds))));

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH; c.weighty = 1; c.weightx = 0.5;
        c.gridx = 0; c.insets = new Insets(0, 0, 0, 7);
        add(buildFormCard(), c);
        c.gridx = 1; c.insets = new Insets(0, 7, 0, 0);
        add(buildTimerCard(), c);
        updateButtons();
    }

    private JPanel buildFormCard() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        FormUtil.addRow(form, 0, "Date", date);
        FormUtil.addRow(form, 1, "Start time", start);
        FormUtil.addRow(form, 2, "End time", end);
        FormUtil.addRow(form, 3, "Task", task);

        JButton save = Theme.primaryButton("Save time log");
        todayBar.setStringPainted(true);
        todayBar.setForeground(Theme.TEAL);
        todayBar.setPreferredSize(new Dimension(100, 22));

        JPanel south = new JPanel(new GridLayout(0, 1, 0, 8));
        south.setOpaque(false);
        south.add(save);
        south.add(formStatus);
        south.add(FormUtil.label("Today's progress"));
        south.add(todayBar);

        JPanel card = Theme.card("Log work hours");
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(form, BorderLayout.NORTH);
        body.add(south, BorderLayout.CENTER);
        card.add(body, BorderLayout.NORTH);

        save.addActionListener(e -> FormUtil.perform(formStatus, () -> ctx.logs().addLog(user.getId(),
                FormUtil.getDate(date), FormUtil.getTime(start), FormUtil.getTime(end), task.getText()), () -> {
            task.setText("");
            refresh();
        }));
        return card;
    }

    private JPanel buildTimerCard() {
        clock.setFont(Theme.TIMER);
        clock.setForeground(Theme.INK);
        JPanel top = new JPanel(new GridBagLayout());
        top.setOpaque(false);
        FormUtil.addRow(top, 0, "Task", timerTask);

        JPanel buttons = new JPanel(new GridLayout(2, 2, 8, 8));
        buttons.setOpaque(false);
        buttons.add(startBtn); buttons.add(pauseBtn); buttons.add(stopBtn); buttons.add(discardBtn);

        JPanel south = new JPanel(new BorderLayout(0, 10));
        south.setOpaque(false);
        south.add(buttons, BorderLayout.NORTH);
        south.add(timerStatus, BorderLayout.CENTER);

        JPanel card = Theme.card("Live timer");
        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);
        body.add(top, BorderLayout.NORTH);
        body.add(clock, BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);
        card.add(body, BorderLayout.CENTER);

        startBtn.addActionListener(e -> {
            if (timerTask.getText().isBlank()) { FormUtil.showError(timerStatus, "Enter the task first."); return; }
            guarded(() -> { timer.start(timerTask.getText().trim()); FormUtil.showOk(timerStatus, "Timer started."); });
        });
        pauseBtn.addActionListener(e -> guarded(() -> {
            if (timer.getState() == TimerService.State.RUNNING) timer.pause(); else timer.resume();
            FormUtil.showOk(timerStatus, timer.getState() == TimerService.State.PAUSED ? "Timer paused." : "Timer running.");
        }));
        stopBtn.addActionListener(e -> {
            if (timer.getState() == TimerService.State.IDLE) return;
            try {
                if (FormUtil.perform(timerStatus, timer::stop, null)) {
                    clock.setText("00:00:00");
                    timerTask.setText("");
                    refresh();
                }
            } catch (InvalidTimerStateException ex) {
                FormUtil.showError(timerStatus, ex.getMessage());
            }
            updateButtons();
        });
        discardBtn.addActionListener(e -> guarded(() -> {
            timer.discard();
            clock.setText("00:00:00");
            FormUtil.showOk(timerStatus, "Session discarded.");
        }));
        return card;
    }

    /** Runs a timer action and turns an illegal-state exception into a message. */
    private void guarded(Runnable action) {
        try {
            action.run();
        } catch (InvalidTimerStateException ex) {
            FormUtil.showError(timerStatus, ex.getMessage());
        }
        updateButtons();
    }

    private void updateButtons() {
        TimerService.State s = timer.getState();
        startBtn.setEnabled(s == TimerService.State.IDLE);
        timerTask.setEnabled(s == TimerService.State.IDLE);
        pauseBtn.setEnabled(s != TimerService.State.IDLE);
        pauseBtn.setText(s == TimerService.State.PAUSED ? "Resume" : "Pause");
        stopBtn.setEnabled(s != TimerService.State.IDLE);
        discardBtn.setEnabled(s != TimerService.State.IDLE);
    }

    /** Updates the "today" progress bar. */
    @Override
    public void refresh() {
        try {
            LocalDate today = LocalDate.now();
            List<TimeLog> logs = ctx.logs().search(user.getId(), today, today, null);
            double hours = logs.stream().mapToDouble(TimeLog::getHours).sum();
            double target = ctx.dailyTarget();
            todayBar.setValue((int) Math.min(100, Math.round(hours / target * 100)));
            todayBar.setString(String.format("%.1f h of %.1f h", hours, target));
        } catch (DatabaseException e) {
            FormUtil.showError(formStatus, e.getMessage());
        }
    }
}
