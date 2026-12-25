package com.ventas.ui;

import javax.swing.*;
import java.awt.*;

/** Colores y componentes reutilizables de la interfaz. */
public final class Theme {
    private Theme() {}
    public static final Color NAVY  = new Color(27, 42, 74);
    public static final Color NAVY2 = new Color(21, 32, 56);
    public static final Color TEAL  = new Color(14, 159, 138);
    public static final Color GREEN = new Color(22, 163, 74);
    public static final Color RED   = new Color(220, 38, 38);
    public static final Color AMBER = new Color(217, 119, 6);
    public static final Color BG    = new Color(243, 246, 250);
    public static final Color CARD  = Color.WHITE;
    public static final Font TITLE  = new Font("SansSerif", Font.BOLD, 20);
    public static final Font BOLD   = new Font("SansSerif", Font.BOLD, 13);
    public static final Font NORMAL = new Font("SansSerif", Font.PLAIN, 13);

    public interface Refreshable { void refresh(); }

    public static JButton button(String text, Color bg) {
        JButton b = new JButton(text);
        b.setBackground(bg); b.setForeground(Color.WHITE);
        b.setFont(BOLD); b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
    public static JLabel title(String text) {
        JLabel l = new JLabel(text); l.setFont(TITLE); l.setForeground(NAVY); return l;
    }
    public static JPanel card(String titulo, String valor, Color color) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(226, 232, 240)),
            BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        JLabel t = new JLabel(titulo); t.setFont(BOLD); t.setForeground(new Color(100, 116, 139));
        JLabel v = new JLabel(valor); v.setFont(new Font("SansSerif", Font.BOLD, 24)); v.setForeground(color);
        p.add(t, BorderLayout.NORTH); p.add(v, BorderLayout.CENTER);
        return p;
    }
    public static JPanel page(String titulo, JComponent centro, JComponent toolbar) {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(BG);
        p.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(title(titulo), BorderLayout.WEST);
        if (toolbar != null) top.add(toolbar, BorderLayout.EAST);
        p.add(top, BorderLayout.NORTH);
        p.add(centro, BorderLayout.CENTER);
        return p;
    }
    public static JTextField searchField(String placeholder) {
        JTextField f = new JTextField(24);
        f.setFont(NORMAL);
        f.setToolTipText(placeholder);
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(203, 213, 225)),
            BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        return f;
    }
}
