package com.timetrack.ui;

import com.timetrack.AppContext;
import com.timetrack.exception.DatabaseException;
import com.timetrack.model.SystemSettings;
import java.awt.*;
import java.time.LocalTime;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Admin tab: form for work hours and break times (system configuration). */
public class SettingsPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final JSpinner workStart = FormUtil.timeSpinner(LocalTime.of(9, 0));
    private final JSpinner workEnd = FormUtil.timeSpinner(LocalTime.of(18, 0));
    private final JSpinner dailyHours = FormUtil.numberSpinner(8, 1, 24, 0.5);
    private final JSpinner breakStart = FormUtil.timeSpinner(LocalTime.of(13, 0));
    private final JSpinner breakMinutes = FormUtil.numberSpinner(60, 0, 240, 5);
    private final JLabel status = FormUtil.statusLabel();

    public SettingsPanel(AppContext ctx) {
        super(new FlowLayout(FlowLayout.LEFT, 0, 0));
        this.ctx = ctx;
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        FormUtil.addRow(form, 0, "Work day starts", workStart);
        FormUtil.addRow(form, 1, "Work day ends", workEnd);
        FormUtil.addRow(form, 2, "Expected hours per day", dailyHours);
        FormUtil.addRow(form, 3, "Break starts", breakStart);
        FormUtil.addRow(form, 4, "Break length (minutes)", breakMinutes);

        JButton save = Theme.primaryButton("Save settings");
        JButton reload = Theme.secondaryButton("Reload");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(save); buttons.add(reload);

        JPanel card = Theme.card("System configuration");
        card.setPreferredSize(new Dimension(520, 380));
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(FormUtil.label("<html>These values define the working-day policy. The 'expected hours per day' is the "
                + "target used by the productivity metrics and charts.</html>"), BorderLayout.NORTH);
        body.add(form, BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(buttons, BorderLayout.NORTH);
        south.add(status, BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);
        card.add(body, BorderLayout.CENTER);
        add(card);

        save.addActionListener(e -> FormUtil.perform(status, () -> {
            SystemSettings s = new SystemSettings();
            s.setWorkStart(FormUtil.getTime(workStart));
            s.setWorkEnd(FormUtil.getTime(workEnd));
            s.setDailyHours(((Number) dailyHours.getValue()).doubleValue());
            s.setBreakStart(FormUtil.getTime(breakStart));
            s.setBreakMinutes(((Number) breakMinutes.getValue()).intValue());
            return ctx.settings().save(s);
        }, null));
        reload.addActionListener(e -> refresh());
    }

    @Override
    public void refresh() {
        try {
            SystemSettings s = ctx.settings().get();
            FormUtil.setTime(workStart, s.getWorkStart());
            FormUtil.setTime(workEnd, s.getWorkEnd());
            dailyHours.setValue(s.getDailyHours());
            FormUtil.setTime(breakStart, s.getBreakStart());
            breakMinutes.setValue(s.getBreakMinutes());
        } catch (DatabaseException e) {
            FormUtil.showError(status, e.getMessage());
        }
    }
}
