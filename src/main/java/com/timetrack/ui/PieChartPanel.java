package com.timetrack.ui;

import java.awt.*;
import java.awt.geom.Arc2D;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JPanel;

/** Hand-drawn pie chart with a legend; small slices beyond the sixth are grouped as "Other". */
public class PieChartPanel extends JPanel {
    private static final Color[] PALETTE = {
        new Color(0x1F7A7A), new Color(0xF2A33A), new Color(0x0F2A2E),
        new Color(0x5BB5A2), new Color(0xC0392B), new Color(0x8E9BA0), new Color(0xB9C9C7)
    };
    private String title = "";
    private final Map<String, Double> slices = new LinkedHashMap<>();

    public PieChartPanel() {
        setBackground(Theme.CARD);
        setPreferredSize(new Dimension(340, 260));
    }

    /** @param data values in descending order (as produced by ReportService) */
    public void setData(String title, Map<String, Double> data) {
        this.title = title;
        slices.clear();
        double other = 0;
        int i = 0;
        for (Map.Entry<String, Double> e : data.entrySet()) {
            if (i++ < 6) slices.put(e.getKey(), e.getValue()); else other += e.getValue();
        }
        if (other > 0) slices.put("Other", other);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(Theme.HEADING);
        g.setColor(Theme.INK);
        g.drawString(title, 14, 22);
        double total = slices.values().stream().mapToDouble(Double::doubleValue).sum();
        if (total <= 0) {
            g.setFont(Theme.BODY);
            g.setColor(Theme.MUTED);
            g.drawString("No data for this period", getWidth() / 2 - 70, getHeight() / 2);
            g.dispose();
            return;
        }
        int size = Math.max(60, Math.min(getHeight() - 60, (int) (getWidth() * 0.5)));
        int x = 16, y = 38 + Math.max(0, (getHeight() - 38 - size) / 2);
        double angle = 90;
        int i = 0;
        for (double v : slices.values()) {
            double extent = -v / total * 360;
            g.setColor(PALETTE[i++ % PALETTE.length]);
            g.fill(new Arc2D.Double(x, y, size, size, angle, extent, Arc2D.PIE));
            angle += extent;
        }
        g.setColor(Theme.CARD);                       // white ring makes it a donut
        int hole = size / 2;
        g.fillOval(x + (size - hole) / 2, y + (size - hole) / 2, hole, hole);

        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        FontMetrics fm = g.getFontMetrics();
        int lx = x + size + 18, ly = y + 12;
        i = 0;
        for (Map.Entry<String, Double> e : slices.entrySet()) {
            g.setColor(PALETTE[i++ % PALETTE.length]);
            g.fillRect(lx, ly - 9, 11, 11);
            g.setColor(Theme.TEXT);
            String name = e.getKey();
            int maxW = getWidth() - lx - 16 - 40;
            while (name.length() > 3 && fm.stringWidth(name) > maxW) name = name.substring(0, name.length() - 2);
            if (!name.equals(e.getKey())) name += "…";
            g.drawString(name + "  " + String.format("%.1fh", e.getValue()), lx + 17, ly + 1);
            ly += 20;
        }
        g.dispose();
    }
}
