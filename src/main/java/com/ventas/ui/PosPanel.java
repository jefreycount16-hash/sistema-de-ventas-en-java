package com.ventas.ui;

import com.ventas.db.Repo;
import com.ventas.model.Models.*;
import com.ventas.util.Util;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

/**
 * Punto de venta: buscar/escanear producto, carrito, cliente, comprobante
 * (boleta/factura/ticket), metodo de pago, descuento, vuelto, credito y ticket.
 * Atajos: F2 cobrar, F3 buscar.
 */
public class PosPanel extends JPanel implements Theme.Refreshable {
    private final User user;
    private final JTextField txtBuscar = Theme.searchField("Buscar por nombre o escanear codigo de barras + Enter");
    private final DefaultTableModel prodModel = Util.model("Codigo", "Producto", "Precio", "Stock");
    private final DefaultTableModel cartModel = Util.model("Producto", "Cant.", "Precio", "Importe");
    private final JTable prodTable = Util.table(prodModel);
    private final JTable cartTable = Util.table(cartModel);
    private final JComboBox<Client> cmbCliente = new JComboBox<>();
    private final JComboBox<String> cmbComprobante = new JComboBox<>(new String[]{"BOLETA", "FACTURA", "TICKET"});
    private final JComboBox<String> cmbPago = new JComboBox<>(
            new String[]{"EFECTIVO", "TARJETA", "YAPE", "PLIN", "TRANSFERENCIA"});
    private final JTextField txtDescuento = new JTextField("0", 6);
    private final JTextField txtRecibido = new JTextField("0", 8);
    private final JCheckBox chkCredito = new JCheckBox("Venta a credito");
    private final JCheckBox chkMayor = new JCheckBox("Precio mayorista");
    private final JLabel lblTotal = new JLabel("S/ 0.00");
    private final JLabel lblDetalle = new JLabel("Subtotal S/ 0.00   IGV S/ 0.00");
    private final JLabel lblVuelto = new JLabel("Vuelto: S/ 0.00");
    private List<Product> productos = new ArrayList<>();
    private final List<SaleItem> carrito = new ArrayList<>();

    public PosPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout(14, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);
        top.add(Theme.title("Punto de Venta"), BorderLayout.WEST);
        txtBuscar.setFont(new Font("SansSerif", Font.PLAIN, 15));
        top.add(txtBuscar, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        // Izquierda: catalogo
        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setBackground(Theme.CARD);
        left.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(226, 232, 240)),
            BorderFactory.createEmptyBorder(12, 14, 14, 14)));
        JLabel hint = new JLabel("Doble clic o Enter para agregar al carrito");
        hint.setForeground(new Color(100, 116, 139));
        left.add(hint, BorderLayout.NORTH);
        left.add(new JScrollPane(prodTable), BorderLayout.CENTER);
        prodTable.getColumnModel().getColumn(1).setPreferredWidth(280);

        // Derecha: carrito y cobro
        JPanel right = new JPanel(new BorderLayout(0, 10));
        right.setPreferredSize(new Dimension(400, 0));
        right.setBackground(Theme.CARD);
        right.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(226, 232, 240)),
            BorderFactory.createEmptyBorder(12, 14, 14, 14)));
        right.add(new JScrollPane(cartTable), BorderLayout.CENTER);

        JPanel cartBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        cartBtns.setOpaque(false);
        JButton mas = Theme.button("+ Cant.", Theme.NAVY);
        JButton menos = Theme.button("- Cant.", Theme.NAVY);
        JButton quitar = Theme.button("Quitar", Theme.RED);
        JButton vaciar = Theme.button("Vaciar", Theme.AMBER);
        cartBtns.add(mas); cartBtns.add(menos); cartBtns.add(quitar); cartBtns.add(vaciar);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.setOpaque(false);
        form.add(new JLabel("Cliente")); form.add(cmbCliente);
        form.add(new JLabel("Comprobante")); form.add(cmbComprobante);
        form.add(new JLabel("Metodo de pago")); form.add(cmbPago);
        form.add(new JLabel("Descuento %")); form.add(txtDescuento);
        form.add(new JLabel("Recibido / abono")); form.add(txtRecibido);
        form.add(chkCredito); form.add(chkMayor);

        lblTotal.setFont(new Font("SansSerif", Font.BOLD, 34));
        lblTotal.setForeground(Theme.NAVY);
        lblTotal.setHorizontalAlignment(SwingConstants.RIGHT);
        lblDetalle.setHorizontalAlignment(SwingConstants.RIGHT);
        lblVuelto.setFont(Theme.BOLD);
        lblVuelto.setHorizontalAlignment(SwingConstants.RIGHT);
        lblVuelto.setForeground(Theme.GREEN);

        JButton cobrar = Theme.button("COBRAR  (F2)", Theme.GREEN);
        cobrar.setFont(new Font("SansSerif", Font.BOLD, 18));
        cobrar.setPreferredSize(new Dimension(0, 56));

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        bottom.add(cartBtns, BorderLayout.NORTH);
        JPanel mid = new JPanel(new BorderLayout(0, 6));
        mid.setOpaque(false);
        mid.add(form, BorderLayout.NORTH);
        JPanel totales = new JPanel(new GridLayout(3, 1));
        totales.setOpaque(false);
        totales.add(lblDetalle); totales.add(lblTotal); totales.add(lblVuelto);
        mid.add(totales, BorderLayout.CENTER);
        bottom.add(mid, BorderLayout.CENTER);
        bottom.add(cobrar, BorderLayout.SOUTH);
        right.add(bottom, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.62);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        // Eventos
        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { cargarProductos(); }
            public void removeUpdate(DocumentEvent e) { cargarProductos(); }
            public void changedUpdate(DocumentEvent e) { cargarProductos(); }
        });
        txtBuscar.addActionListener(e -> agregarDesdeBusqueda());
        prodTable.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && prodTable.getSelectedRow() >= 0)
                    agregar(productos.get(prodTable.convertRowIndexToModel(prodTable.getSelectedRow())));
            }
        });
        mas.addActionListener(e -> cambiarCantidad(1));
        menos.addActionListener(e -> cambiarCantidad(-1));
        quitar.addActionListener(e -> {
            int r = cartTable.getSelectedRow();
            if (r >= 0) { carrito.remove(cartTable.convertRowIndexToModel(r)); pintarCarrito(); }
        });
        vaciar.addActionListener(e -> { carrito.clear(); pintarCarrito(); });
        cobrar.addActionListener(e -> cobrar());
        DocumentListener recalc = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { pintarTotales(); }
            public void removeUpdate(DocumentEvent e) { pintarTotales(); }
            public void changedUpdate(DocumentEvent e) { pintarTotales(); }
        };
        txtDescuento.getDocument().addDocumentListener(recalc);
        txtRecibido.getDocument().addDocumentListener(recalc);
        chkCredito.addActionListener(e -> pintarTotales());

        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("F2"), "cobrar");
        getActionMap().put("cobrar", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { cobrar(); }
        });
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("F3"), "buscar");
        getActionMap().put("buscar", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { txtBuscar.requestFocus(); txtBuscar.selectAll(); }
        });

        cmbCliente.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                super.getListCellRendererComponent(l, v, i, s, f);
                if (v instanceof Client) setText(((Client) v).nombre);
                return this;
            }
        });
        refresh();
    }

    @Override public void refresh() {
        cargarProductos();
        try {
            Client sel = (Client) cmbCliente.getSelectedItem();
            cmbCliente.removeAllItems();
            for (Client c : Repo.clients("")) cmbCliente.addItem(c);
            if (sel != null)
                for (int i = 0; i < cmbCliente.getItemCount(); i++)
                    if (cmbCliente.getItemAt(i).id == sel.id) cmbCliente.setSelectedIndex(i);
        } catch (Exception e) { Util.error(this, e); }
        pintarCarrito();
    }

    private void cargarProductos() {
        try {
            productos = Repo.products(txtBuscar.getText());
            prodModel.setRowCount(0);
            for (Product p : productos)
                prodModel.addRow(new Object[]{ p.codigo, p.nombre,
                        Util.money(chkMayor.isSelected() && p.precioMayor > 0 ? p.precioMayor : p.precioVenta),
                        Util.num(p.stock) + " " + p.unidad });
        } catch (Exception e) { /* mientras escribe */ }
    }

    private void agregarDesdeBusqueda() {
        String texto = txtBuscar.getText().trim();
        if (texto.isEmpty()) return;
        try {
            Product exacto = Repo.productByCode(texto); // lector de codigo de barras
            if (exacto != null) { agregar(exacto); txtBuscar.setText(""); return; }
            if (!productos.isEmpty()) { agregar(productos.get(0)); txtBuscar.setText(""); }
            else Util.error(this, "Producto no encontrado: " + texto);
        } catch (Exception e) { Util.error(this, e); }
    }

    private void agregar(Product p) {
        if (p.stock <= 0) { Util.error(this, "Sin stock: " + p.nombre); return; }
        for (SaleItem it : carrito) {
            if (it.productoId == p.id) {
                if (it.cantidad + 1 > p.stock) { Util.error(this, "Stock insuficiente de " + p.nombre); return; }
                it.cantidad += 1; pintarCarrito(); return;
            }
        }
        SaleItem it = new SaleItem();
        it.productoId = p.id; it.codigo = p.codigo; it.nombre = p.nombre; it.cantidad = 1;
        it.precio = chkMayor.isSelected() && p.precioMayor > 0 ? p.precioMayor : p.precioVenta;
        it.costo = p.precioCompra;
        carrito.add(it);
        pintarCarrito();
    }

    private void cambiarCantidad(double delta) {
        int r = cartTable.getSelectedRow();
        if (r < 0) return;
        SaleItem it = carrito.get(cartTable.convertRowIndexToModel(r));
        it.cantidad += delta;
        if (it.cantidad <= 0) carrito.remove(it);
        pintarCarrito();
    }

    private double subtotalBruto() { return carrito.stream().mapToDouble(SaleItem::importe).sum(); }
    private double descuento() { return subtotalBruto() * Util.parse(txtDescuento.getText()) / 100.0; }
    private double total() { return Math.max(0, subtotalBruto() - descuento()); }

    private void pintarCarrito() {
        cartModel.setRowCount(0);
        for (SaleItem it : carrito)
            cartModel.addRow(new Object[]{ it.nombre, Util.num(it.cantidad),
                    Util.money(it.precio), Util.money(it.importe()) });
        pintarTotales();
    }
    private void pintarTotales() {
        double total = total();
        double igv = total - total / (1 + Repo.igvRate());
        lblTotal.setText(Util.money(total));
        lblDetalle.setText("Op. gravada " + Util.money(total - igv) + "   IGV " + Util.money(igv));
        double recibido = Util.parse(txtRecibido.getText());
        if (chkCredito.isSelected())
            lblVuelto.setText("Saldo a credito: " + Util.money(Math.max(0, total - recibido)));
        else
            lblVuelto.setText("Vuelto: " + Util.money(Math.max(0, recibido - total)));
    }

    private void cobrar() {
        if (carrito.isEmpty()) { Util.error(this, "El carrito esta vacio"); return; }
        Client cliente = (Client) cmbCliente.getSelectedItem();
        boolean credito = chkCredito.isSelected();
        double total = total();
        double recibido = Util.parse(txtRecibido.getText());
        if (credito && (cliente == null || cliente.nombre.equalsIgnoreCase("PUBLICO GENERAL"))) {
            Util.error(this, "Para vender a credito seleccione un cliente registrado"); return;
        }
        if (!credito && "EFECTIVO".equals(cmbPago.getSelectedItem()) && recibido < total) {
            // si no escribio el monto, se asume pago exacto
            if (recibido == 0) recibido = total;
            else { Util.error(this, "El monto recibido es menor al total"); return; }
        }
        if (!credito && !"EFECTIVO".equals(cmbPago.getSelectedItem())) recibido = total;

        Sale sale = new Sale();
        sale.clienteId = cliente == null ? 0 : cliente.id;
        sale.cliente = cliente == null ? "PUBLICO GENERAL" : cliente.nombre;
        sale.usuario = user.usuario;
        sale.comprobante = (String) cmbComprobante.getSelectedItem();
        sale.metodo = (String) cmbPago.getSelectedItem();
        sale.descuento = descuento();
        sale.total = total;
        sale.igv = total - total / (1 + Repo.igvRate());
        sale.subtotal = total - sale.igv;
        sale.recibido = recibido;
        sale.vuelto = credito ? 0 : Math.max(0, recibido - total);
        sale.credito = credito;
        sale.saldo = credito ? Math.max(0, total - recibido) : 0;

        try {
            List<SaleItem> items = new ArrayList<>(carrito);
            Repo.createSale(sale, items);
            carrito.clear();
            txtDescuento.setText("0"); txtRecibido.setText("0"); chkCredito.setSelected(false);
            pintarCarrito(); cargarProductos();
            Util.showTicket(this, sale, items);
            txtBuscar.requestFocus();
        } catch (Exception e) { Util.error(this, e); }
    }
}
