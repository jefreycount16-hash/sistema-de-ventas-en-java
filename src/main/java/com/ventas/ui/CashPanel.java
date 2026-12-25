package com.ventas.ui;

import com.ventas.db.Repo;
import com.ventas.model.Models.*;
import com.ventas.util.Util;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/** Apertura/cierre de caja, movimientos y arqueo. */
public class CashPanel extends JPanel implements Theme.Refreshable {
    private final User user;
    private final JLabel lblEstado = new JLabel("");
    private final DefaultTableModel movModel = Util.model("Fecha", "Tipo", "Concepto", "Monto", "Usuario");
    private final DefaultTableModel histModel = Util.model(
            "Apertura", "Cierre", "Usuario", "Inicial", "Esperado", "Contado", "Diferencia", "Estado");

    public CashPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Theme.title("Caja"), BorderLayout.WEST);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton abrir = Theme.button("Abrir caja", Theme.GREEN);
        JButton ingreso = Theme.button("Ingreso", Theme.TEAL);
        JButton egreso = Theme.button("Egreso / gasto", Theme.AMBER);
        JButton cerrar = Theme.button("Cerrar caja", Theme.RED);
        btns.add(abrir); btns.add(ingreso); btns.add(egreso); btns.add(cerrar);
        top.add(btns, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        lblEstado.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblEstado.setForeground(Theme.NAVY);
        center.add(lblEstado, BorderLayout.NORTH);
        JPanel tables = new JPanel(new GridLayout(2, 1, 0, 12));
        tables.setOpaque(false);
        tables.add(new JScrollPane(Util.table(movModel)));
        tables.add(new JScrollPane(Util.table(histModel)));
        center.add(tables, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        abrir.addActionListener(e -> {
            String v = JOptionPane.showInputDialog(this, "Monto inicial en caja", "100.00");
            if (v == null) return;
            try { Repo.openCash(Util.parse(v), user.usuario); refresh(); }
            catch (Exception ex) { Util.error(this, ex); }
        });
        ingreso.addActionListener(e -> movimiento("INGRESO"));
        egreso.addActionListener(e -> movimiento("EGRESO"));
        cerrar.addActionListener(e -> {
            try {
                CashSession s = Repo.currentCash();
                if (s == null) { Util.error(this, "No hay caja abierta"); return; }
                double esperado = Repo.cashExpected(s.id);
                String v = JOptionPane.showInputDialog(this,
                    "Efectivo esperado: " + Util.money(esperado) + "\nMonto contado en caja:",
                    String.format("%.2f", esperado));
                if (v == null) return;
                double contado = Util.parse(v);
                Repo.closeCash(s, contado);
                refresh();
                Util.info(this, "Caja cerrada.\nEsperado: " + Util.money(esperado) +
                        "\nContado: " + Util.money(contado) +
                        "\nDiferencia: " + Util.money(contado - esperado));
            } catch (Exception ex) { Util.error(this, ex); }
        });
        refresh();
    }

    private void movimiento(String tipo) {
        try {
            if (Repo.currentCash() == null) { Util.error(this, "Primero abra la caja"); return; }
        } catch (Exception e) { Util.error(this, e); return; }
        String[] v = Util.form(this, tipo.equals("INGRESO") ? "Ingreso de caja" : "Egreso / gasto",
            new String[]{"Concepto", "Monto"}, new String[]{"", "0"});
        if (v == null || v[0].isBlank() || Util.parse(v[1]) <= 0) return;
        try {
            Repo.addCashMovement(tipo, v[0], Util.parse(v[1]), user.usuario);
            refresh();
        } catch (Exception e) { Util.error(this, e); }
    }

    @Override public void refresh() {
        try {
            CashSession s = Repo.currentCash();
            movModel.setRowCount(0);
            if (s == null) {
                lblEstado.setText("Caja CERRADA - abra la caja para registrar movimientos de efectivo");
            } else {
                lblEstado.setText("Caja ABIERTA desde " + s.apertura + "  |  Inicial: " +
                        Util.money(s.montoInicial) + "  |  Esperado ahora: " +
                        Util.money(Repo.cashExpected(s.id)));
                for (String[] row : Repo.cashMovements(s.id)) movModel.addRow(row);
            }
            histModel.setRowCount(0);
            for (CashSession h : Repo.cashHistory())
                histModel.addRow(new Object[]{ h.apertura, h.cierre, h.usuario,
                        Util.money(h.montoInicial), Util.money(h.esperado),
                        Util.money(h.montoContado), Util.money(h.diferencia), h.estado });
        } catch (Exception e) { Util.error(this, e); }
    }
}
