package com.ventas.ui;

import com.ventas.db.Repo;
import com.ventas.model.Models.*;
import com.ventas.util.Util;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** Ventas a credito y registro de abonos. */
public class CreditsPanel extends JPanel implements Theme.Refreshable {
    private final User user;
    private final DefaultTableModel model = Util.model(
            "Folio", "Fecha", "Cliente", "Total", "Abonado", "Saldo");
    private final DefaultTableModel abonosModel = Util.model("Fecha", "Monto", "Metodo", "Usuario");
    private final JTable table = Util.table(model);
    private List<Sale> creditos = List.of();

    public CreditsPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout()); setBackground(Theme.BG);
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbar.setOpaque(false);
        JButton abonar = Theme.button("Registrar abono", Theme.GREEN);
        toolbar.add(abonar);

        JPanel center = new JPanel(new GridLayout(2, 1, 0, 12));
        center.setOpaque(false);
        center.add(new JScrollPane(table));
        JPanel ab = new JPanel(new BorderLayout(0, 6));
        ab.setOpaque(false);
        JLabel l = new JLabel("Abonos de la venta seleccionada");
        l.setFont(Theme.BOLD); l.setForeground(Theme.NAVY);
        ab.add(l, BorderLayout.NORTH);
        ab.add(new JScrollPane(Util.table(abonosModel)), BorderLayout.CENTER);
        center.add(ab);
        add(Theme.page("Creditos por cobrar", center, toolbar), BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> cargarAbonos());
        abonar.addActionListener(e -> {
            Sale s = seleccionado(); if (s == null) return;
            String[] v = Util.form(this, "Abono a " + s.folio + " (saldo " + Util.money(s.saldo) + ")",
                new String[]{"Monto", "Metodo (EFECTIVO/YAPE/PLIN/TARJETA/TRANSFERENCIA)"},
                new String[]{ String.format("%.2f", s.saldo), "EFECTIVO" });
            if (v == null) return;
            double monto = Util.parse(v[0]);
            if (monto <= 0 || monto > s.saldo + 0.001) {
                Util.error(this, "Monto invalido (maximo el saldo)"); return;
            }
            try {
                Repo.addCreditPayment(s, monto, v[1].toUpperCase(), user.usuario);
                refresh(); Util.info(this, "Abono registrado");
            } catch (Exception ex) { Util.error(this, ex); }
        });
        refresh();
    }

    private Sale seleccionado() {
        int r = table.getSelectedRow();
        if (r < 0) { Util.error(this, "Seleccione un credito"); return null; }
        return creditos.get(table.convertRowIndexToModel(r));
    }
    private void cargarAbonos() {
        int r = table.getSelectedRow();
        abonosModel.setRowCount(0);
        if (r < 0) return;
        try {
            Sale s = creditos.get(table.convertRowIndexToModel(r));
            for (String[] row : Repo.creditPayments(s.id)) abonosModel.addRow(row);
        } catch (Exception ignored) {}
    }
    @Override public void refresh() {
        try {
            creditos = Repo.credits();
            model.setRowCount(0);
            for (Sale s : creditos)
                model.addRow(new Object[]{ s.folio, s.fecha, s.cliente, Util.money(s.total),
                        Util.money(s.total - s.saldo), Util.money(s.saldo) });
            abonosModel.setRowCount(0);
        } catch (Exception e) { Util.error(this, e); }
    }
}
