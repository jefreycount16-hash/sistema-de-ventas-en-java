package com.ventas.ui;

import com.ventas.db.Repo;
import com.ventas.model.Models.*;
import com.ventas.util.Util;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;
import java.util.List;

/** Compras a proveedores: al registrar, el stock aumenta y se actualiza el costo. */
public class PurchasesPanel extends JPanel implements Theme.Refreshable {
    private final User user;
    private final JComboBox<Supplier> cmbProveedor = new JComboBox<>();
    private final JTextField txtBuscar = Theme.searchField("Buscar producto para comprar");
    private final JTextField txtNota = new JTextField(18);
    private final JCheckBox chkCaja = new JCheckBox("Pagar desde caja", true);
    private final DefaultTableModel prodModel = Util.model("Codigo", "Producto", "Costo actual", "Stock");
    private final DefaultTableModel detModel = Util.model("Producto", "Cant.", "Costo", "Importe");
    private final DefaultTableModel histModel = Util.model("Nro", "Fecha", "Proveedor", "Usuario", "Total", "Nota");
    private final JTable prodTable = Util.table(prodModel);
    private final JTable detTable = Util.table(detModel);
    private final JLabel lblTotal = new JLabel("Total: S/ 0.00");
    private List<Product> productos = new ArrayList<>();
    private final List<PurchaseItem> detalle = new ArrayList<>();

    public PurchasesPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        add(Theme.title("Compras"), BorderLayout.NORTH);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        top.add(new JLabel("Proveedor")); top.add(cmbProveedor);
        top.add(txtBuscar);
        top.add(new JLabel("Nota")); top.add(txtNota); top.add(chkCaja);

        JPanel center = new JPanel(new GridLayout(1, 2, 14, 0));
        center.setOpaque(false);
        center.add(new JScrollPane(prodTable));

        JPanel right = new JPanel(new BorderLayout(0, 8));
        right.setOpaque(false);
        right.add(new JScrollPane(detTable), BorderLayout.CENTER);
        JPanel rightBottom = new JPanel(new BorderLayout(8, 0));
        rightBottom.setOpaque(false);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        btns.setOpaque(false);
        JButton quitar = Theme.button("Quitar", Theme.RED);
        JButton registrar = Theme.button("REGISTRAR COMPRA", Theme.GREEN);
        btns.add(quitar);
        lblTotal.setFont(new Font("SansSerif", Font.BOLD, 18));
        lblTotal.setForeground(Theme.NAVY);
        rightBottom.add(btns, BorderLayout.WEST);
        rightBottom.add(lblTotal, BorderLayout.CENTER);
        rightBottom.add(registrar, BorderLayout.EAST);
        right.add(rightBottom, BorderLayout.SOUTH);
        center.add(right);

        JPanel main = new JPanel(new BorderLayout(0, 10));
        main.setOpaque(false);
        main.add(top, BorderLayout.NORTH);
        main.add(center, BorderLayout.CENTER);

        JPanel hist = new JPanel(new BorderLayout(0, 6));
        hist.setOpaque(false);
        JLabel lh = new JLabel("Historial de compras"); lh.setFont(Theme.BOLD); lh.setForeground(Theme.NAVY);
        hist.add(lh, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(Util.table(histModel));
        sp.setPreferredSize(new Dimension(0, 170));
        hist.add(sp, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, main, hist);
        split.setResizeWeight(0.68); split.setBorder(null);
        add(split, BorderLayout.CENTER);

        cmbProveedor.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                super.getListCellRendererComponent(l, v, i, s, f);
                if (v instanceof Supplier) setText(((Supplier) v).nombre);
                return this;
            }
        });
        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { cargarProductos(); }
            public void removeUpdate(DocumentEvent e) { cargarProductos(); }
            public void changedUpdate(DocumentEvent e) { cargarProductos(); }
        });
        prodTable.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && prodTable.getSelectedRow() >= 0)
                    agregar(productos.get(prodTable.convertRowIndexToModel(prodTable.getSelectedRow())));
            }
        });
        quitar.addActionListener(e -> {
            int r = detTable.getSelectedRow();
            if (r >= 0) { detalle.remove(detTable.convertRowIndexToModel(r)); pintar(); }
        });
        registrar.addActionListener(e -> registrar());
        refresh();
    }

    private void agregar(Product p) {
        String[] v = Util.form(this, "Comprar: " + p.nombre,
            new String[]{"Cantidad", "Costo unitario"},
            new String[]{"1", String.valueOf(p.precioCompra)});
        if (v == null) return;
        PurchaseItem it = new PurchaseItem();
        it.productoId = p.id; it.codigo = p.codigo; it.nombre = p.nombre;
        it.cantidad = Util.parse(v[0]); it.costo = Util.parse(v[1]);
        if (it.cantidad <= 0) { Util.error(this, "Cantidad invalida"); return; }
        detalle.add(it); pintar();
    }
    private void pintar() {
        detModel.setRowCount(0);
        double total = 0;
        for (PurchaseItem it : detalle) {
            detModel.addRow(new Object[]{ it.nombre, Util.num(it.cantidad),
                    Util.money(it.costo), Util.money(it.importe()) });
            total += it.importe();
        }
        lblTotal.setText("Total: " + Util.money(total));
    }
    private void registrar() {
        if (detalle.isEmpty()) { Util.error(this, "Agregue productos a la compra"); return; }
        Supplier s = (Supplier) cmbProveedor.getSelectedItem();
        try {
            int id = Repo.createPurchase(s == null ? 0 : s.id, user.usuario,
                    txtNota.getText(), detalle, chkCaja.isSelected());
            detalle.clear(); txtNota.setText(""); pintar(); refresh();
            Util.info(this, "Compra Nro " + id + " registrada. Stock actualizado.");
        } catch (Exception e) { Util.error(this, e); }
    }
    private void cargarProductos() {
        try {
            productos = Repo.products(txtBuscar.getText());
            prodModel.setRowCount(0);
            for (Product p : productos)
                prodModel.addRow(new Object[]{ p.codigo, p.nombre,
                        Util.money(p.precioCompra), Util.num(p.stock) });
        } catch (Exception ignored) {}
    }
    @Override public void refresh() {
        cargarProductos();
        try {
            cmbProveedor.removeAllItems();
            for (Supplier s : Repo.suppliers("")) cmbProveedor.addItem(s);
            histModel.setRowCount(0);
            for (Purchase p : Repo.purchases())
                histModel.addRow(new Object[]{ p.id, p.fecha, p.proveedor, p.usuario,
                        Util.money(p.total), p.nota });
        } catch (Exception e) { Util.error(this, e); }
    }
}
