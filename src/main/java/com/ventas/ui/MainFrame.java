package com.ventas.ui;

import com.ventas.db.Repo;
import com.ventas.model.Models.User;
import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/** Ventana principal: menu lateral de modulos + area de contenido (como el TkPOS del video). */
public class MainFrame extends JFrame {
    private final User user;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, JPanel> panels = new LinkedHashMap<>();
    private final Map<String, JButton> menuButtons = new LinkedHashMap<>();

    public MainFrame(User user) {
        super("Sistema de Ventas - " + Repo.config("empresa", "MI NEGOCIO"));
        this.user = user;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 780);
        setMinimumSize(new Dimension(1100, 650));
        setLocationRelativeTo(null);

        boolean admin = "Admin".equalsIgnoreCase(user.rol);
        panels.put("Inicio", new DashboardPanel());
        panels.put("Punto de Venta", new PosPanel(user));
        panels.put("Productos", new ProductsPanel());
        panels.put("Clientes", new ClientsPanel());
        if (admin) panels.put("Proveedores", new SuppliersPanel());
        if (admin) panels.put("Compras", new PurchasesPanel(user));
        panels.put("Ventas", new SalesPanel(user));
        panels.put("Creditos", new CreditsPanel(user));
        panels.put("Caja", new CashPanel(user));
        if (admin) panels.put("Reportes", new ReportsPanel());
        if (admin) panels.put("Usuarios", new UsersPanel());
        if (admin) panels.put("Configuracion", new SettingsPanel());

        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Theme.NAVY2);
        sidebar.setPreferredSize(new Dimension(228, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(18, 14, 18, 14));

        JLabel empresa = new JLabel(Repo.config("empresa", "MI NEGOCIO"));
        empresa.setFont(new Font("SansSerif", Font.BOLD, 17));
        empresa.setForeground(Color.WHITE);
        JLabel quien = new JLabel(user.nombre + " (" + user.rol + ")");
        quien.setForeground(new Color(148, 197, 255));
        quien.setFont(new Font("SansSerif", Font.PLAIN, 12));
        sidebar.add(empresa); sidebar.add(Box.createVerticalStrut(2)); sidebar.add(quien);
        sidebar.add(Box.createVerticalStrut(20));

        for (String name : panels.keySet()) {
            JButton b = new JButton(name);
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            b.setHorizontalAlignment(SwingConstants.LEFT);
            b.setFont(Theme.BOLD);
            b.setFocusPainted(false);
            b.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addActionListener(e -> show(name));
            menuButtons.put(name, b);
            sidebar.add(b);
            sidebar.add(Box.createVerticalStrut(4));
            content.add(panels.get(name), name);
        }
        sidebar.add(Box.createVerticalGlue());
        JButton salir = Theme.button("Cerrar sesion", Theme.RED);
        salir.setAlignmentX(Component.LEFT_ALIGNMENT);
        salir.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        salir.addActionListener(e -> { dispose(); new LoginFrame().setVisible(true); });
        sidebar.add(salir);

        add(sidebar, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        show("Inicio");
    }

    private void show(String name) {
        cards.show(content, name);
        menuButtons.forEach((k, b) -> {
            boolean activo = k.equals(name);
            b.setBackground(activo ? Theme.TEAL : Theme.NAVY2);
            b.setForeground(Color.WHITE);
        });
        JPanel p = panels.get(name);
        if (p instanceof Theme.Refreshable) ((Theme.Refreshable) p).refresh();
    }
}
