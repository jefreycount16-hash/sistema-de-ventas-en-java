package com.ventas.ui;

import com.ventas.db.Repo;
import com.ventas.model.Models.*;
import com.ventas.util.Util;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/** Panel de inicio con indicadores, ultimas ventas y alertas de stock. */
public class DashboardPanel extends JPanel implements Theme.Refreshable {
    private final JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
    private final DefaultTableModel ventasModel = Util.model("Folio", "Fecha", "Cliente", "Pago", "Total", "Estado");
    private final DefaultTableModel stockModel = Util.model("Codigo", "Producto", "Stock", "Stock min.");

    public DashboardPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        add(Theme.title("Inicio"), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        cards.setOpaque(false);
        center.add(cards, BorderLayout.NORTH);

        JPanel tables = new JPanel(new GridLayout(1, 2, 14, 0));
        tables.setOpaque(false);
        tables.add(panelConTitulo("Ultimas ventas", new JScrollPane(Util.table(ventasModel))));
        tables.add(panelConTitulo("Alerta: stock bajo", new JScrollPane(Util.table(stockModel))));
        center.add(tables, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
        refresh();
    }

    private JPanel panelConTitulo(String titulo, JComponent c) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(Theme.CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(226, 232, 240)),
            BorderFactory.createEmptyBorder(12, 14, 14, 14)));
        JLabel l = new JLabel(titulo); l.setFont(Theme.BOLD); l.setForeground(Theme.NAVY);
        p.add(l, BorderLayout.NORTH); p.add(c, BorderLayout.CENTER);
        return p;
    }

    @Override public void refresh() {
        try {
            double hoy = Repo.scalar("SELECT COALESCE(SUM(total),0) FROM ventas WHERE estado='COMPLETADA' AND date(fecha)=date('now','localtime')");
            double mes = Repo.scalar("SELECT COALESCE(SUM(total),0) FROM ventas WHERE estado='COMPLETADA' AND strftime('%Y-%m',fecha)=strftime('%Y-%m','now','localtime')");
            double productos = Repo.scalar("SELECT COUNT(*) FROM productos WHERE activo=1");
            double creditos = Repo.scalar("SELECT COALESCE(SUM(saldo),0) FROM ventas WHERE es_credito=1 AND estado='COMPLETADA'");
            cards.removeAll();
            cards.add(Theme.card("VENTAS DE HOY", Util.money(hoy), Theme.TEAL));
            cards.add(Theme.card("VENTAS DEL MES", Util.money(mes), Theme.NAVY));
            cards.add(Theme.card("PRODUCTOS", String.format("%.0f", productos), Theme.AMBER));
            cards.add(Theme.card("CREDITOS POR COBRAR", Util.money(creditos), Theme.RED));
            cards.revalidate(); cards.repaint();

            ventasModel.setRowCount(0);
            String desde = LocalDate.now().minusDays(30).toString();
            List<Sale> ventas = Repo.sales("", desde, LocalDate.now().toString());
            for (int i = 0; i < Math.min(12, ventas.size()); i++) {
                Sale s = ventas.get(i);
                ventasModel.addRow(new Object[]{ s.folio, s.fecha, s.cliente, s.metodo,
                        Util.money(s.total), s.estado });
            }
            stockModel.setRowCount(0);
            for (Product p : Repo.lowStock())
                stockModel.addRow(new Object[]{ p.codigo, p.nombre, Util.num(p.stock), Util.num(p.stockMin) });
        } catch (Exception e) { Util.error(this, e); }
    }
}
