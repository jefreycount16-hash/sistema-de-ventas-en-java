package com.ventas.ui;

import com.ventas.db.Repo;
import com.ventas.model.Models.User;
import com.ventas.util.Util;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** Usuarios del sistema (Admin / Cajero). */
public class UsersPanel extends JPanel implements Theme.Refreshable {
    private final DefaultTableModel model = Util.model("Usuario", "Nombre", "Rol", "Activo");
    private final JTable table = Util.table(model);
    private List<User> usuarios = List.of();

    public UsersPanel() {
        setLayout(new BorderLayout()); setBackground(Theme.BG);
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbar.setOpaque(false);
        JButton nuevo = Theme.button("Nuevo usuario", Theme.TEAL);
        JButton eliminar = Theme.button("Eliminar", Theme.RED);
        toolbar.add(nuevo); toolbar.add(eliminar);
        add(Theme.page("Usuarios", new JScrollPane(table), toolbar), BorderLayout.CENTER);

        nuevo.addActionListener(e -> {
            String[] v = Util.form(this, "Nuevo usuario",
                new String[]{"Usuario", "Nombre completo", "Clave", "Rol (Admin/Cajero)"},
                new String[]{"", "", "", "Cajero"});
            if (v == null) return;
            if (v[0].isBlank() || v[2].isBlank()) { Util.error(this, "Usuario y clave obligatorios"); return; }
            try {
                Repo.createUser(v[0], v[2], v[1], v[3].equalsIgnoreCase("Admin") ? "Admin" : "Cajero");
                refresh();
            } catch (Exception ex) { Util.error(this, "No se pudo crear: " + ex.getMessage()); }
        });
        eliminar.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r < 0) { Util.error(this, "Seleccione un usuario"); return; }
            User u = usuarios.get(table.convertRowIndexToModel(r));
            if (u.usuario.equalsIgnoreCase("Admin")) { Util.error(this, "No se puede eliminar el Admin principal"); return; }
            if (!Util.confirm(this, "Eliminar al usuario " + u.usuario + "?") || !Util.askPin(this)) return;
            try { Repo.deleteUser(u.id); refresh(); } catch (Exception ex) { Util.error(this, ex); }
        });
        refresh();
    }

    @Override public void refresh() {
        try {
            usuarios = Repo.users();
            model.setRowCount(0);
            for (User u : usuarios)
                model.addRow(new Object[]{ u.usuario, u.nombre, u.rol, u.activo ? "Si" : "No" });
        } catch (Exception e) { Util.error(this, e); }
    }
}
