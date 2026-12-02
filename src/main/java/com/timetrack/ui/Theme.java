package com.timetrack.ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

/** Central place for colours, fonts and reusable styled components (consistent UI/UX). */
public final class Theme {
    public static final Color INK    = new Color(0x0F2A2E);   // dark teal - header
    public static final Color TEAL   = new Color(0x1F7A7A);   // primary actions
    public static final Color AMBER  = new Color(0xF2A33A);   // accent (timer, targets)
    public static final Color BG     = new Color(0xF4F7F6);   // window background
    public static final Color CARD   = Color.WHITE;
    public static final Color TEXT   = new Color(0x1B2B2E);
    public static final Color MUTED  = new Color(0x6B7C80);
    public static final Color BORDER = new Color(0xD5DEDD);
    public static final Color DANGER = new Color(0xC0392B);
    public static final Color OK     = new Color(0x2E7D4F);

    public static final Font TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 22);
    public static final Font HEADING = new Font(Font.SANS_SERIF, Font.BOLD, 15);
    public static final Font BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    public static final Font BIG_NUMBER = new Font(Font.SANS_SERIF, Font.BOLD, 28);
    public static final Font TIMER = new Font(Font.MONOSPACED, Font.BOLD, 52);

    private Theme() { }

    /** Call once at start-up: cross-platform look & feel plus tab colours that match the palette. */
    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // keep the default look & feel
        }
        UIManager.put("TabbedPane.contentAreaColor", BG);
        UIManager.put("TabbedPane.selected", CARD);
        UIManager.put("TabbedPane.tabAreaBackground", BG);
        UIManager.put("TabbedPane.light", BORDER);
        UIManager.put("TabbedPane.highlight", BORDER);
        UIManager.put("TabbedPane.shadow", BORDER);
        UIManager.put("TabbedPane.darkShadow", BORDER);
        UIManager.put("TabbedPane.focus", INK);
        UIManager.put("TabbedPane.tabInsets", new Insets(8, 18, 8, 18));
        UIManager.put("TabbedPane.contentBorderInsets", new Insets(1, 0, 0, 0));
    }

    public static JButton primaryButton(String text) { return button(text, TEAL, Color.WHITE); }
    public static JButton accentButton(String text) { return button(text, AMBER, INK); }
    public static JButton secondaryButton(String text) { return button(text, new Color(0xE3EBEA), TEXT); }
    public static JButton dangerButton(String text) { return button(text, DANGER, Color.WHITE); }

    private static JButton button(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setFont(HEADING);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(8, 14, 8, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** White panel with a thin border and a bold title - the building block of every screen. */
    public static JPanel card(String title) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(CARD);
        p.setBorder(new CompoundBorder(new LineBorder(BORDER, 1, true), new EmptyBorder(14, 14, 14, 14)));
        if (title != null) {
            JLabel l = new JLabel(title);
            l.setFont(HEADING);
            l.setForeground(INK);
            p.add(l, BorderLayout.NORTH);
        }
        return p;
    }

    /** Plain page background with the standard outer margin. */
    public static JPanel page(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(BG);
        p.setBorder(new EmptyBorder(14, 14, 14, 14));
        return p;
    }

    public static void styleTable(JTable t) {
        t.setFont(BODY);
        t.setRowHeight(28);
        t.setGridColor(BORDER);
        t.setSelectionBackground(new Color(0xCFE8E6));
        t.setSelectionForeground(INK);
        t.getTableHeader().setFont(HEADING);
        t.getTableHeader().setBackground(new Color(0xE3EBEA));
        t.getTableHeader().setForeground(INK);
        t.setFillsViewportHeight(true);
        t.setAutoCreateRowSorter(true);
    }
}
