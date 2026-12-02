package com.timetrack.ui;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.JPanel;

/** Hand-drawn bar chart (no external library) with an optional dashed target line. */
public class BarChartPanel extends JPanel {
    private String title = "";
    private final List<String> labels = new ArrayList<>();
    private final List<Double> values = new ArrayList<>();
    private double target = -1;
    private String unit = "h";

    public BarChartPanel() {
        setBackground(Theme.CARD);
        setPreferredSize(new Dimension(420, 260));
    }

    /** @param target value for the dashed line, or a negative number for none */
    public void setData(String title, Map<String, Double> data, double target) {
        this.title = title;
        this.target = target;
        labels.clear();
        values.clear();
        data.forEach((k, v) -> { labels.add(k); values.add(v); });
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int left = 44, right = 16, top = 38, bottom = 36;
        int w = getWidth() - left - right, h = getHeight() - top - bottom;

        g.setFont(Theme.HEADING);
        g.setColor(Theme.INK);
        g.drawString(title, 14, 22);
        if (values.isEmpty() || w < 40 || h < 40) {
            g.setFont(Theme.BODY);
            g.setColor(Theme.MUTED);
            g.drawString("No data for this period", getWidth() / 2 - 70, getHeight() / 2);
            g.dispose();
            return;
        }

        double max = Math.max(values.stream().mapToDouble(Double::doubleValue).max().orElse(1), target);
        double step = niceStep(Math.max(max, 1) / 4);
        double axisMax = Math.ceil(max / step) * step;
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        FontMetrics fm = g.getFontMetrics();

        for (double v = 0; v <= axisMax + 1e-9; v += step) {           // grid + y axis labels
            int y = top + h - (int) Math.round(v / axisMax * h);
            g.setColor(Theme.BORDER);
            g.drawLine(left, y, left + w, y);
            g.setColor(Theme.MUTED);
            String t = trim(v);
            g.drawString(t, left - 6 - fm.stringWidth(t), y + 4);
        }

        int n = values.size();
        double slot = (double) w / n;
        double barW = Math.min(46, slot * 0.62);
        int every = (int) Math.ceil(n / Math.max(1.0, w / 54.0));      // skip x labels when crowded
        for (int i = 0; i < n; i++) {
            double x = left + slot * i + (slot - barW) / 2;
            int bh = (int) Math.round(values.get(i) / axisMax * h);
            g.setColor(Theme.TEAL);
            if (bh > 0) g.fill(new Rectangle2D.Double(x, top + h - bh, barW, bh));
            g.setColor(Theme.TEXT);
            if (barW >= 24 && values.get(i) > 0) {
                String t = trim(values.get(i));
                g.drawString(t, (int) (x + barW / 2 - fm.stringWidth(t) / 2.0), top + h - bh - 4);
            }
            if (i % every == 0) {
                g.setColor(Theme.MUTED);
                String lab = labels.get(i);
                g.drawString(lab, (int) (x + barW / 2 - fm.stringWidth(lab) / 2.0), top + h + 16);
            }
        }
        if (target > 0) {                                                // dashed target line
            int y = top + h - (int) Math.round(target / axisMax * h);
            g.setColor(Theme.AMBER);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{7f, 5f}, 0f));
            g.drawLine(left, y, left + w, y);
            g.setStroke(new BasicStroke(1f));
            String t = "Target " + trim(target) + unit;
            g.drawString(t, left + w - fm.stringWidth(t), y - 5);
        }
        g.dispose();
    }

    private static double niceStep(double raw) {
        double mag = Math.pow(10, Math.floor(Math.log10(raw)));
        double norm = raw / mag;
        return (norm <= 1 ? 1 : norm <= 2 ? 2 : norm <= 5 ? 5 : 10) * mag;
    }

    private static String trim(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format("%.1f", v);
    }
}
