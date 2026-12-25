package com.ventas.ui;

import com.ventas.db.Repo;
import com.ventas.model.Models.*;
import com.ventas.util.Util;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/** Historial de ventas: detalle, anulacion con PIN y reimpresion de ticket. */
public class SalesPanel extends JPanel implements Theme.Refreshable {
    private final User user;
    private final JTextField txtBuscar = Theme.searchField("Folio, cliente o cajero");
    private final JTextField txtDesde = new JTextField(LocalDate.now().withDayOfMonth(1).toString(), 10);
    private final JTextField txtHasta = new JTextField(LocalDate.now().toString(), 10);
    private final DefaultTableModel model = Util.model(
            "Folio", "Fecha", "Cliente", "Comprobante", "Pago", "Total", "Saldo", "Estado", "Cajero");
    private final JTable table = Util.table(model);
    private final JLabel lblResumen = new JLabel("");
    private List<Sale> ventas = List.of();

    public SalesPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout()); setBackground(Theme.BG);
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbar.setOpaque(false);
        JButton buscar = Theme.button("Buscar", Theme.NAVY);
        JButton detalle = Theme.button("Ver detalle", Theme.TEAL);
        JButton ticket = Theme.button("Reimprimir ticket", Theme.AMBER);
        JButton anular = Theme.button("Anular venta", Theme.RED);
        toolbar.add(txtBuscar);
        toolbar.add(new JLabel("Desde")); toolbar.add(txtDesde);
        toolbar.add(new JLabel("Hasta")); toolbar.add(txtHasta);
        toolbar.add(buscar); toolbar.add(detalle); toolbar.add(ticket); toolbar.add(anular);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        lblResumen.setFont(Theme.BOLD); lblResumen.setForeground(Theme.NAVY);
        center.add(lblResumen, BorderLayout.SOUTH);
        add(Theme.page("Ventas", center, toolbar), BorderLayout.CENTER);

        buscar.addActionListener(e -> refresh());
        txtBuscar.addActionListener(e -> refresh());
        detalle.addActionListener(e -> verDetalle());
        ticket.addActionListener(e -> {
            Sale s = seleccionado(); if (s == null) return;
            try { Util.showTicket(this, s, Repo.saleItems(s.id)); }
            catch (Exception ex) { Util.error(this, ex); }
        });
        anular.addActionListener(e -> {
            Sale s = seleccionado(); if (s == null) return;
            if ("ANULADA".equals(s.estado)) { Util.error(this, "Ya esta anulada"); return; }
            if (!Util.confirm(this, "Anular la venta " + s.folio + "? Se devolvera el stock.")
                    || !Util.askPin(this)) return;
            try { Repo.voidSale(s, user.usuario); refresh(); Util.info(this, "Venta anulada"); }
            catch (Exception ex) { Util.error(this, ex); }
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) verDetalle();
            }
        });
        refresh();
    }

    private Sale seleccionado() {
        int r = table.getSelectedRow();
        if (r < 0) { Util.error(this, "Seleccione una venta"); return null; }
        return ventas.get(table.convertRowIndexToModel(r));
    }
    private void verDetalle() {
        Sale s = seleccionado(); if (s == null) return;
        try {
            DefaultTableModel m = Util.model("Codigo", "Producto", "Cant.", "Precio", "Importe");
            for (SaleItem it : Repo.saleItems(s.id))
                m.addRow(new Object[]{ it.codigo, it.nombre, Util.num(it.cantidad),
                        Util.money(it.precio), Util.money(it.importe()) });
            JPanel p = new JPanel(new BorderLayout(0, 8));
            p.add(new JLabel(s.comprobante + " " + s.folio + "  |  " + s.fecha +
                    "  |  Cliente: " + s.cliente + "  |  Total: " + Util.money(s.total)), BorderLayout.NORTH);
            JScrollPane sp = new JScrollPane(Util.table(m));
            sp.setPreferredSize(new Dimension(640, 260));
            p.add(sp, BorderLayout.CENTER);
            JOptionPane.showMessageDialog(this, p, "Detalle de venta", JOptionPane.PLAIN_MESSAGE);
        } catch (Exception e) { Util.error(this, e); }
    }
    @Override public void refresh() {
        try {
            ventas = Repo.sales(txtBuscar.getText(), txtDesde.getText().trim(), txtHasta.getText().trim());
            model.setRowCount(0);
            double total = 0; int validas = 0;
            for (Sale s : ventas) {
                model.addRow(new Object[]{ s.folio, s.fecha, s.cliente, s.comprobante, s.metodo,
                        Util.money(s.total), Util.money(s.saldo), s.estado, s.usuario });
                if ("COMPLETADA".equals(s.estado)) { total += s.total; validas++; }
            }
            lblResumen.setText(validas + " ventas validas  |  Total: " + Util.money(total));
        } catch (Exception e) { Util.error(this, e); }
    }
}
