package com.ventas.ui;

import com.ventas.db.Repo;
import com.ventas.model.Models.Product;
import com.ventas.util.Util;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.List;

/** Inventario: alta/edicion de productos, codigo de barras, precios y stock minimo. */
public class ProductsPanel extends JPanel implements Theme.Refreshable {
    private final JTextField txtBuscar = Theme.searchField("Buscar producto o codigo");
    private final DefaultTableModel model = Util.model(
            "Codigo", "Producto", "Categoria", "Compra", "Venta", "Mayor", "Stock", "Min.", "Unidad");
    private final JTable table = Util.table(model);
    private List<Product> productos = List.of();

    public ProductsPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.BG);
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbar.setOpaque(false);
        JButton nuevo = Theme.button("Nuevo producto", Theme.TEAL);
        JButton editar = Theme.button("Editar", Theme.NAVY);
        JButton eliminar = Theme.button("Eliminar", Theme.RED);
        JButton categoria = Theme.button("Nueva categoria", Theme.AMBER);
        toolbar.add(txtBuscar); toolbar.add(categoria); toolbar.add(nuevo);
        toolbar.add(editar); toolbar.add(eliminar);
        add(Theme.page("Productos", new JScrollPane(table), toolbar), BorderLayout.CENTER);

        // Resalta en rojo el stock bajo
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                    boolean foc, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                int m = t.convertRowIndexToModel(row);
                if (!sel && m < productos.size() && productos.get(m).stock <= productos.get(m).stockMin)
                    c.setBackground(new Color(254, 226, 226));
                else if (!sel) c.setBackground(Color.WHITE);
                return c;
            }
        });

        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        nuevo.addActionListener(e -> editar(null));
        editar.addActionListener(e -> { Product p = seleccionado(); if (p != null) editar(p); });
        eliminar.addActionListener(e -> {
            Product p = seleccionado();
            if (p == null || !Util.confirm(this, "Eliminar " + p.nombre + "?") || !Util.askPin(this)) return;
            try { Repo.deleteProduct(p.id); refresh(); } catch (Exception ex) { Util.error(this, ex); }
        });
        categoria.addActionListener(e -> {
            String nombre = JOptionPane.showInputDialog(this, "Nombre de la categoria");
            if (nombre == null || nombre.isBlank()) return;
            try { Repo.addCategory(nombre); Util.info(this, "Categoria creada"); }
            catch (Exception ex) { Util.error(this, ex); }
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) { Product p = seleccionado(); if (p != null) editar(p); }
            }
        });
        refresh();
    }

    private Product seleccionado() {
        int r = table.getSelectedRow();
        if (r < 0) { Util.error(this, "Seleccione un producto"); return null; }
        return productos.get(table.convertRowIndexToModel(r));
    }

    private void editar(Product p) {
        boolean nuevo = p == null;
        String[] v = Util.form(this, nuevo ? "Nuevo producto" : "Editar producto",
            new String[]{"Codigo de barras (vacio = automatico)", "Nombre", "Categoria",
                         "Precio de compra", "Precio de venta", "Precio mayorista",
                         "Stock", "Stock minimo", "Unidad (UND/KG/LT)"},
            nuevo ? new String[]{"", "", "General", "0", "0", "0", "0", "5", "UND"}
                  : new String[]{ p.codigo, p.nombre, p.categoria,
                        String.valueOf(p.precioCompra), String.valueOf(p.precioVenta),
                        String.valueOf(p.precioMayor), Util.num(p.stock),
                        Util.num(p.stockMin), p.unidad });
        if (v == null) return;
        if (v[1].isBlank()) { Util.error(this, "El nombre es obligatorio"); return; }
        Product x = nuevo ? new Product() : p;
        x.codigo = v[0].isBlank() ? "775" + System.currentTimeMillis() % 10000000000L : v[0];
        x.nombre = v[1]; x.categoria = v[2].isBlank() ? "General" : v[2];
        x.precioCompra = Util.parse(v[3]); x.precioVenta = Util.parse(v[4]);
        x.precioMayor = Util.parse(v[5]); x.stock = Util.parse(v[6]);
        x.stockMin = Util.parse(v[7]); x.unidad = v[8].isBlank() ? "UND" : v[8].toUpperCase();
        try { Repo.saveProduct(x); refresh(); }
        catch (Exception e) { Util.error(this, "No se pudo guardar (codigo duplicado?): " + e.getMessage()); }
    }

    @Override public void refresh() {
        try {
            productos = Repo.products(txtBuscar.getText());
            model.setRowCount(0);
            for (Product p : productos)
                model.addRow(new Object[]{ p.codigo, p.nombre, p.categoria,
                        Util.money(p.precioCompra), Util.money(p.precioVenta),
                        Util.money(p.precioMayor), Util.num(p.stock), Util.num(p.stockMin), p.unidad });
        } catch (Exception e) { Util.error(this, e); }
    }
}
