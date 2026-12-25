package com.ventas.ui;

import com.ventas.db.Repo;
import com.ventas.model.Models.Client;
import com.ventas.util.Util;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** Clientes con DNI/RUC y limite de credito. */
public class ClientsPanel extends JPanel implements Theme.Refreshable {
    private final JTextField txtBuscar = Theme.searchField("Buscar cliente o documento");
    private final DefaultTableModel model = Util.model(
            "Documento", "Nombre / Razon social", "Telefono", "Direccion", "Email", "Limite credito");
    private final JTable table = Util.table(model);
    private List<Client> clientes = List.of();

    public ClientsPanel() {
        setLayout(new BorderLayout()); setBackground(Theme.BG);
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbar.setOpaque(false);
        JButton nuevo = Theme.button("Nuevo cliente", Theme.TEAL);
        JButton editar = Theme.button("Editar", Theme.NAVY);
        JButton eliminar = Theme.button("Eliminar", Theme.RED);
        toolbar.add(txtBuscar); toolbar.add(nuevo); toolbar.add(editar); toolbar.add(eliminar);
        add(Theme.page("Clientes", new JScrollPane(table), toolbar), BorderLayout.CENTER);

        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        nuevo.addActionListener(e -> editar(null));
        editar.addActionListener(e -> { Client c = seleccionado(); if (c != null) editar(c); });
        eliminar.addActionListener(e -> {
            Client c = seleccionado();
            if (c == null || !Util.confirm(this, "Eliminar a " + c.nombre + "?") || !Util.askPin(this)) return;
            try { Repo.deleteClient(c.id); refresh(); }
            catch (Exception ex) { Util.error(this, "No se puede eliminar (tiene ventas asociadas)"); }
        });
        refresh();
    }

    private Client seleccionado() {
        int r = table.getSelectedRow();
        if (r < 0) { Util.error(this, "Seleccione un cliente"); return null; }
        return clientes.get(table.convertRowIndexToModel(r));
    }
    private void editar(Client c) {
        boolean nuevo = c == null;
        String[] v = Util.form(this, nuevo ? "Nuevo cliente" : "Editar cliente",
            new String[]{"DNI / RUC", "Nombre / Razon social", "Telefono", "Direccion", "Email", "Limite de credito"},
            nuevo ? new String[]{"", "", "", "", "", "0"}
                  : new String[]{ c.documento, c.nombre, c.telefono, c.direccion, c.email,
                                  String.valueOf(c.limiteCredito) });
        if (v == null) return;
        if (v[1].isBlank()) { Util.error(this, "El nombre es obligatorio"); return; }
        Client x = nuevo ? new Client() : c;
        x.documento = v[0]; x.nombre = v[1]; x.telefono = v[2];
        x.direccion = v[3]; x.email = v[4]; x.limiteCredito = Util.parse(v[5]);
        try { Repo.saveClient(x); refresh(); } catch (Exception e) { Util.error(this, e); }
    }
    @Override public void refresh() {
        try {
            clientes = Repo.clients(txtBuscar.getText());
            model.setRowCount(0);
            for (Client c : clientes)
                model.addRow(new Object[]{ c.documento, c.nombre, c.telefono, c.direccion,
                        c.email, Util.money(c.limiteCredito) });
        } catch (Exception e) { Util.error(this, e); }
    }
}
