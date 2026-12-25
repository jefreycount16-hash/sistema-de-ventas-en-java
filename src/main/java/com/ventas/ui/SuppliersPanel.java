package com.ventas.ui;

import com.ventas.db.Repo;
import com.ventas.model.Models.Supplier;
import com.ventas.util.Util;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** Proveedores. */
public class SuppliersPanel extends JPanel implements Theme.Refreshable {
    private final JTextField txtBuscar = Theme.searchField("Buscar proveedor o RUC");
    private final DefaultTableModel model = Util.model(
            "RUC", "Proveedor", "Contacto", "Telefono", "Direccion", "Email");
    private final JTable table = Util.table(model);
    private List<Supplier> proveedores = List.of();

    public SuppliersPanel() {
        setLayout(new BorderLayout()); setBackground(Theme.BG);
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbar.setOpaque(false);
        JButton nuevo = Theme.button("Nuevo proveedor", Theme.TEAL);
        JButton editar = Theme.button("Editar", Theme.NAVY);
        JButton eliminar = Theme.button("Eliminar", Theme.RED);
        toolbar.add(txtBuscar); toolbar.add(nuevo); toolbar.add(editar); toolbar.add(eliminar);
        add(Theme.page("Proveedores", new JScrollPane(table), toolbar), BorderLayout.CENTER);

        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        nuevo.addActionListener(e -> editar(null));
        editar.addActionListener(e -> { Supplier s = seleccionado(); if (s != null) editar(s); });
        eliminar.addActionListener(e -> {
            Supplier s = seleccionado();
            if (s == null || !Util.confirm(this, "Eliminar a " + s.nombre + "?") || !Util.askPin(this)) return;
            try { Repo.deleteSupplier(s.id); refresh(); }
            catch (Exception ex) { Util.error(this, "No se puede eliminar (tiene compras asociadas)"); }
        });
        refresh();
    }

    private Supplier seleccionado() {
        int r = table.getSelectedRow();
        if (r < 0) { Util.error(this, "Seleccione un proveedor"); return null; }
        return proveedores.get(table.convertRowIndexToModel(r));
    }
    private void editar(Supplier s) {
        boolean nuevo = s == null;
        String[] v = Util.form(this, nuevo ? "Nuevo proveedor" : "Editar proveedor",
            new String[]{"RUC", "Nombre / Razon social", "Contacto", "Telefono", "Direccion", "Email"},
            nuevo ? new String[]{"", "", "", "", "", ""}
                  : new String[]{ s.ruc, s.nombre, s.contacto, s.telefono, s.direccion, s.email });
        if (v == null) return;
        if (v[1].isBlank()) { Util.error(this, "El nombre es obligatorio"); return; }
        Supplier x = nuevo ? new Supplier() : s;
        x.ruc = v[0]; x.nombre = v[1]; x.contacto = v[2];
        x.telefono = v[3]; x.direccion = v[4]; x.email = v[5];
        try { Repo.saveSupplier(x); refresh(); } catch (Exception e) { Util.error(this, e); }
    }
    @Override public void refresh() {
        try {
            proveedores = Repo.suppliers(txtBuscar.getText());
            model.setRowCount(0);
            for (Supplier s : proveedores)
                model.addRow(new Object[]{ s.ruc, s.nombre, s.contacto, s.telefono, s.direccion, s.email });
        } catch (Exception e) { Util.error(this, e); }
    }
}
