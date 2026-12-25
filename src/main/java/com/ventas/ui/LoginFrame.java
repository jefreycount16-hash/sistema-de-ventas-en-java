package com.ventas.ui;

import com.ventas.db.Repo;
import com.ventas.model.Models.User;
import com.ventas.util.Util;
import javax.swing.*;
import java.awt.*;

/** Pantalla de acceso. Usuario inicial: Admin / admin (como en el video). */
public class LoginFrame extends JFrame {
    private final JTextField txtUsuario = new JTextField("Admin", 20);
    private final JPasswordField txtClave = new JPasswordField(20);

    public LoginFrame() {
        super("Sistema de Ventas - Acceso");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(430, 520);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.NAVY);

        JLabel logo = new JLabel("PUNTO DE VENTA", SwingConstants.CENTER);
        logo.setFont(new Font("SansSerif", Font.BOLD, 28));
        logo.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Sistema de Ventas Java + SQLite", SwingConstants.CENTER);
        sub.setForeground(new Color(148, 197, 255));
        sub.setFont(Theme.NORMAL);
        JPanel head = new JPanel(new GridLayout(2, 1, 0, 4));
        head.setOpaque(false);
        head.setBorder(BorderFactory.createEmptyBorder(34, 20, 10, 20));
        head.add(logo); head.add(sub);
        root.add(head, BorderLayout.NORTH);

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(24, 30, 24, 30));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(5, 0, 5, 0);

        g.gridy = 0; card.add(new JLabel("Usuario"), g);
        txtUsuario.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g.gridy = 1; card.add(txtUsuario, g);
        g.gridy = 2; card.add(new JLabel("Contrasena"), g);
        txtClave.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g.gridy = 3; card.add(txtClave, g);

        JButton btnIngresar = Theme.button("INGRESAR", Theme.TEAL);
        btnIngresar.setFont(new Font("SansSerif", Font.BOLD, 15));
        g.gridy = 4; g.insets = new Insets(16, 0, 6, 0); card.add(btnIngresar, g);

        JButton btnRegistrar = new JButton("Registrar nuevo usuario");
        btnRegistrar.setBorderPainted(false); btnRegistrar.setContentAreaFilled(false);
        btnRegistrar.setForeground(Theme.NAVY); btnRegistrar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        g.gridy = 5; g.insets = new Insets(4, 0, 4, 0); card.add(btnRegistrar, g);

        JLabel hint = new JLabel("Acceso inicial: Admin / admin", SwingConstants.CENTER);
        hint.setForeground(new Color(100, 116, 139)); hint.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.gridy = 6; card.add(hint, g);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setBorder(BorderFactory.createEmptyBorder(16, 34, 34, 34));
        wrap.add(card, BorderLayout.CENTER);
        root.add(wrap, BorderLayout.CENTER);
        setContentPane(root);

        btnIngresar.addActionListener(e -> login());
        txtClave.addActionListener(e -> login());
        txtUsuario.addActionListener(e -> txtClave.requestFocus());
        btnRegistrar.addActionListener(e -> register());
    }

    private void login() {
        try {
            User u = Repo.login(txtUsuario.getText(), new String(txtClave.getPassword()));
            if (u == null) { Util.error(this, "Usuario o contrasena incorrectos"); return; }
            dispose();
            new MainFrame(u).setVisible(true);
        } catch (Exception e) { Util.error(this, e); }
    }

    private void register() {
        String[] v = Util.form(this, "Registrar usuario",
            new String[]{"Codigo de registro", "Usuario", "Nombre completo", "Clave", "Rol (Admin/Cajero)"},
            new String[]{"", "", "", "", "Cajero"});
        if (v == null) return;
        if (!v[0].equals(Repo.config("codigo_registro", "1234"))) {
            Util.error(this, "Codigo de registro incorrecto"); return;
        }
        if (v[1].isBlank() || v[3].isBlank()) { Util.error(this, "Usuario y clave son obligatorios"); return; }
        try {
            Repo.createUser(v[1], v[3], v[2], v[4].equalsIgnoreCase("Admin") ? "Admin" : "Cajero");
            Util.info(this, "Usuario creado. Ya puede ingresar.");
            txtUsuario.setText(v[1]); txtClave.requestFocus();
        } catch (Exception e) { Util.error(this, "No se pudo crear: " + e.getMessage()); }
    }
}
