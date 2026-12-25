package com.ventas.ui;

import com.ventas.db.Repo;
import com.ventas.model.Models.Product;
import com.ventas.util.Util;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

/** Reportes: ventas por dia, productos mas vendidos, ganancia y exportacion a Excel (CSV). */
public class ReportsPanel extends JPanel implements Theme.Refreshable {
    private final JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
    private final DefaultTableModel diaModel = Util.model("Fecha", "Nro ventas", "Total");
    private final DefaultTableModel topModel = Util.model("Producto", "Cantidad", "Importe", "Ganancia aprox.");
    private final DefaultTableModel stockModel = Util.model("Codigo", "Producto", "Stock", "Min.");

    public ReportsPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Theme.title("Reportes"), BorderLayout.WEST);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton expVentas = Theme.button("Exportar ventas", Theme.TEAL);
        JButton expProd = Theme.button("Exportar productos", Theme.NAVY);
        JButton expCli = Theme.button("Exportar clientes", Theme.AMBER);
        btns.add(expVentas); btns.add(expProd); btns.add(expCli);
        top.add(btns, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        cards.setOpaque(false);
        center.add(cards, BorderLayout.NORTH);
        JPanel tables = new JPanel(new GridLayout(1, 3, 14, 0));
        tables.setOpaque(false);
        tables.add(conTitulo("Ventas ultimos 14 dias", diaModel));
        tables.add(conTitulo("Productos mas vendidos", topModel));
        tables.add(conTitulo("Stock bajo", stockModel));
        center.add(tables, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        expVentas.addActionListener(e -> {
            try {
                List<String[]> filas = new ArrayList<>();
                Repo.sales("", LocalDate.now().minusYears(5).toString(), LocalDate.now().toString())
                    .forEach(s -> filas.add(new String[]{ s.folio, s.fecha, s.cliente, s.comprobante,
                        s.metodo, String.format("%.2f", s.total), s.estado, s.usuario }));
                Util.exportCsv(this, "ventas.csv",
                    new String[]{"Folio","Fecha","Cliente","Comprobante","Pago","Total","Estado","Cajero"}, filas);
            } catch (Exception ex) { Util.error(this, ex); }
        });
        expProd.addActionListener(e -> {
            try {
                List<String[]> filas = new ArrayList<>();
                for (Product p : Repo.products(""))
                    filas.add(new String[]{ p.codigo, p.nombre, p.categoria,
                        String.format("%.2f", p.precioCompra), String.format("%.2f", p.precioVenta),
                        Util.num(p.stock) });
                Util.exportCsv(this, "productos.csv",
                    new String[]{"Codigo","Producto","Categoria","Compra","Venta","Stock"}, filas);
            } catch (Exception ex) { Util.error(this, ex); }
        });
        expCli.addActionListener(e -> {
            try {
                List<String[]> filas = new ArrayList<>();
                Repo.clients("").forEach(c -> filas.add(new String[]{
                    c.documento, c.nombre, c.telefono, c.direccion, c.email }));
                Util.exportCsv(this, "clientes.csv",
                    new String[]{"Documento","Nombre","Telefono","Direccion","Email"}, filas);
            } catch (Exception ex) { Util.error(this, ex); }
        });
        refresh();
    }

    private JPanel conTitulo(String titulo, DefaultTableModel m) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(Theme.CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(226, 232, 240)),
            BorderFactory.createEmptyBorder(12, 14, 14, 14)));
        JLabel l = new JLabel(titulo); l.setFont(Theme.BOLD); l.setForeground(Theme.NAVY);
        p.add(l, BorderLayout.NORTH);
        p.add(new JScrollPane(Util.table(m)), BorderLayout.CENTER);
        return p;
    }

    @Override public void refresh() {
        try {
            double hoy = Repo.scalar("SELECT COALESCE(SUM(total),0) FROM ventas WHERE estado='COMPLETADA' AND date(fecha)=date('now','localtime')");
            double mes = Repo.scalar("SELECT COALESCE(SUM(total),0) FROM ventas WHERE estado='COMPLETADA' AND strftime('%Y-%m',fecha)=strftime('%Y-%m','now','localtime')");
            double ganancia = Repo.scalar("SELECT COALESCE(SUM(d.cantidad*(d.precio-d.costo)),0) FROM venta_detalle d JOIN ventas v ON v.id=d.venta_id WHERE v.estado='COMPLETADA' AND strftime('%Y-%m',v.fecha)=strftime('%Y-%m','now','localtime')");
            double inventario = Repo.scalar("SELECT COALESCE(SUM(stock*precio_compra),0) FROM productos WHERE activo=1");
            cards.removeAll();
            cards.add(Theme.card("VENTAS HOY", Util.money(hoy), Theme.TEAL));
            cards.add(Theme.card("VENTAS DEL MES", Util.money(mes), Theme.NAVY));
            cards.add(Theme.card("GANANCIA DEL MES", Util.money(ganancia), Theme.GREEN));
            cards.add(Theme.card("VALOR INVENTARIO", Util.money(inventario), Theme.AMBER));
            cards.revalidate(); cards.repaint();

            diaModel.setRowCount(0);
            for (String[] r : Repo.salesByDay()) diaModel.addRow(r);
            topModel.setRowCount(0);
            for (String[] r : Repo.topProducts()) topModel.addRow(r);
            stockModel.setRowCount(0);
            for (Product p : Repo.lowStock())
                stockModel.addRow(new Object[]{ p.codigo, p.nombre, Util.num(p.stock), Util.num(p.stockMin) });
        } catch (Exception e) { Util.error(this, e); }
    }
}
