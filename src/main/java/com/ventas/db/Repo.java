package com.ventas.db;

import com.ventas.model.Models.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Todas las consultas SQL del sistema. Cada metodo abre y cierra su conexion. */
public final class Repo {
    private Repo() {}
    public static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static String now() { return LocalDateTime.now().format(FMT); }

    // ---------- Configuracion ----------
    public static Map<String,String> config() throws SQLException {
        Map<String,String> m = new HashMap<>();
        try (Connection c = Database.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT clave,valor FROM config")) {
            while (rs.next()) m.put(rs.getString(1), rs.getString(2));
        }
        return m;
    }
    public static String config(String clave, String defecto) {
        try { return config().getOrDefault(clave, defecto); } catch (Exception e) { return defecto; }
    }
    public static double igvRate() {
        try { return Double.parseDouble(config("igv","18")) / 100.0; } catch (Exception e) { return 0.18; }
    }
    public static void saveConfig(Map<String,String> values) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO config(clave,valor) VALUES(?,?) ON CONFLICT(clave) DO UPDATE SET valor=excluded.valor")) {
            for (Map.Entry<String,String> e : values.entrySet()) {
                ps.setString(1, e.getKey()); ps.setString(2, e.getValue()); ps.executeUpdate();
            }
        }
    }

    // ---------- Usuarios ----------
    public static User login(String usuario, String clave) throws SQLException {
        String sql = "SELECT * FROM usuarios WHERE usuario=? COLLATE NOCASE AND clave_hash=? AND activo=1";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, usuario.trim()); ps.setString(2, Database.hash(clave));
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapUser(rs) : null; }
        }
    }
    public static List<User> users() throws SQLException {
        List<User> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM usuarios ORDER BY usuario")) {
            while (rs.next()) list.add(mapUser(rs));
        }
        return list;
    }
    public static void createUser(String usuario, String clave, String nombre, String rol) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO usuarios(usuario,clave_hash,nombre,rol) VALUES(?,?,?,?)")) {
            ps.setString(1, usuario.trim()); ps.setString(2, Database.hash(clave));
            ps.setString(3, nombre); ps.setString(4, rol); ps.executeUpdate();
        }
    }
    public static void deleteUser(int id) throws SQLException { delete("usuarios", id); }
    private static User mapUser(ResultSet rs) throws SQLException {
        User u = new User(); u.id = rs.getInt("id"); u.usuario = rs.getString("usuario");
        u.nombre = rs.getString("nombre"); u.rol = rs.getString("rol"); u.activo = rs.getInt("activo") == 1;
        return u;
    }

    // ---------- Categorias ----------
    public static List<String> categories() throws SQLException {
        List<String> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT nombre FROM categorias ORDER BY nombre")) {
            while (rs.next()) list.add(rs.getString(1));
        }
        return list;
    }
    public static void addCategory(String nombre) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT OR IGNORE INTO categorias(nombre) VALUES(?)")) {
            ps.setString(1, nombre.trim()); ps.executeUpdate();
        }
    }

    // ---------- Productos ----------
    public static List<Product> products(String buscar) throws SQLException {
        String sql = "SELECT * FROM productos WHERE activo=1 AND (nombre LIKE ? OR codigo LIKE ? OR categoria LIKE ?) ORDER BY nombre";
        List<Product> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            String q = "%" + (buscar == null ? "" : buscar.trim()) + "%";
            ps.setString(1, q); ps.setString(2, q); ps.setString(3, q);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(mapProduct(rs)); }
        }
        return list;
    }
    public static Product productByCode(String codigo) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM productos WHERE codigo=? AND activo=1")) {
            ps.setString(1, codigo.trim());
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapProduct(rs) : null; }
        }
    }
    public static List<Product> lowStock() throws SQLException {
        List<Product> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                 "SELECT * FROM productos WHERE activo=1 AND stock<=stock_min ORDER BY stock")) {
            while (rs.next()) list.add(mapProduct(rs));
        }
        return list;
    }
    public static void saveProduct(Product p) throws SQLException {
        if (p.categoria != null && !p.categoria.isBlank()) addCategory(p.categoria);
        String sql = p.id == 0
            ? "INSERT INTO productos(codigo,nombre,categoria,precio_compra,precio_venta,precio_mayor,stock,stock_min,unidad) VALUES(?,?,?,?,?,?,?,?,?)"
            : "UPDATE productos SET codigo=?,nombre=?,categoria=?,precio_compra=?,precio_venta=?,precio_mayor=?,stock=?,stock_min=?,unidad=? WHERE id=?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.codigo); ps.setString(2, p.nombre); ps.setString(3, p.categoria);
            ps.setDouble(4, p.precioCompra); ps.setDouble(5, p.precioVenta); ps.setDouble(6, p.precioMayor);
            ps.setDouble(7, p.stock); ps.setDouble(8, p.stockMin); ps.setString(9, p.unidad);
            if (p.id != 0) ps.setInt(10, p.id);
            ps.executeUpdate();
        }
    }
    public static void deleteProduct(int id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE productos SET activo=0 WHERE id=?")) {
            ps.setInt(1, id); ps.executeUpdate();
        }
    }
    private static Product mapProduct(ResultSet rs) throws SQLException {
        Product p = new Product(); p.id = rs.getInt("id"); p.codigo = rs.getString("codigo");
        p.nombre = rs.getString("nombre"); p.categoria = rs.getString("categoria");
        p.precioCompra = rs.getDouble("precio_compra"); p.precioVenta = rs.getDouble("precio_venta");
        p.precioMayor = rs.getDouble("precio_mayor"); p.stock = rs.getDouble("stock");
        p.stockMin = rs.getDouble("stock_min"); p.unidad = rs.getString("unidad");
        return p;
    }

    // ---------- Clientes ----------
    public static List<Client> clients(String buscar) throws SQLException {
        String sql = "SELECT * FROM clientes WHERE nombre LIKE ? OR documento LIKE ? ORDER BY nombre";
        List<Client> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            String q = "%" + (buscar == null ? "" : buscar.trim()) + "%";
            ps.setString(1, q); ps.setString(2, q);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Client cl = new Client(); cl.id = rs.getInt("id");
                    cl.documento = rs.getString("documento"); cl.nombre = rs.getString("nombre");
                    cl.telefono = rs.getString("telefono"); cl.direccion = rs.getString("direccion");
                    cl.email = rs.getString("email"); cl.limiteCredito = rs.getDouble("limite_credito");
                    list.add(cl);
                }
            }
        }
        return list;
    }
    public static void saveClient(Client cl) throws SQLException {
        String sql = cl.id == 0
            ? "INSERT INTO clientes(documento,nombre,telefono,direccion,email,limite_credito) VALUES(?,?,?,?,?,?)"
            : "UPDATE clientes SET documento=?,nombre=?,telefono=?,direccion=?,email=?,limite_credito=? WHERE id=?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, cl.documento); ps.setString(2, cl.nombre); ps.setString(3, cl.telefono);
            ps.setString(4, cl.direccion); ps.setString(5, cl.email); ps.setDouble(6, cl.limiteCredito);
            if (cl.id != 0) ps.setInt(7, cl.id);
            ps.executeUpdate();
        }
    }
    public static void deleteClient(int id) throws SQLException { delete("clientes", id); }

    // ---------- Proveedores ----------
    public static List<Supplier> suppliers(String buscar) throws SQLException {
        String sql = "SELECT * FROM proveedores WHERE nombre LIKE ? OR ruc LIKE ? ORDER BY nombre";
        List<Supplier> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            String q = "%" + (buscar == null ? "" : buscar.trim()) + "%";
            ps.setString(1, q); ps.setString(2, q);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Supplier s = new Supplier(); s.id = rs.getInt("id"); s.ruc = rs.getString("ruc");
                    s.nombre = rs.getString("nombre"); s.contacto = rs.getString("contacto");
                    s.telefono = rs.getString("telefono"); s.direccion = rs.getString("direccion");
                    s.email = rs.getString("email"); list.add(s);
                }
            }
        }
        return list;
    }
    public static void saveSupplier(Supplier s) throws SQLException {
        String sql = s.id == 0
            ? "INSERT INTO proveedores(ruc,nombre,contacto,telefono,direccion,email) VALUES(?,?,?,?,?,?)"
            : "UPDATE proveedores SET ruc=?,nombre=?,contacto=?,telefono=?,direccion=?,email=? WHERE id=?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.ruc); ps.setString(2, s.nombre); ps.setString(3, s.contacto);
            ps.setString(4, s.telefono); ps.setString(5, s.direccion); ps.setString(6, s.email);
            if (s.id != 0) ps.setInt(7, s.id);
            ps.executeUpdate();
        }
    }
    public static void deleteSupplier(int id) throws SQLException { delete("proveedores", id); }

    private static void delete(String tabla, int id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM " + tabla + " WHERE id=?")) {
            ps.setInt(1, id); ps.executeUpdate();
        }
    }

    // ---------- Ventas ----------
    /** Registra la venta, descuenta stock y mueve caja en una sola transaccion. */
    public static Sale createSale(Sale sale, List<SaleItem> items) throws SQLException {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                sale.fecha = now();
                int id;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO ventas(fecha,cliente_id,usuario,comprobante,metodo_pago,subtotal,igv,descuento,total,recibido,vuelto,estado,es_credito,saldo) VALUES(?,?,?,?,?,?,?,?,?,?,?,'COMPLETADA',?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, sale.fecha);
                    if (sale.clienteId > 0) ps.setInt(2, sale.clienteId); else ps.setNull(2, Types.INTEGER);
                    ps.setString(3, sale.usuario); ps.setString(4, sale.comprobante);
                    ps.setString(5, sale.metodo); ps.setDouble(6, sale.subtotal);
                    ps.setDouble(7, sale.igv); ps.setDouble(8, sale.descuento);
                    ps.setDouble(9, sale.total); ps.setDouble(10, sale.recibido);
                    ps.setDouble(11, sale.vuelto); ps.setInt(12, sale.credito ? 1 : 0);
                    ps.setDouble(13, sale.saldo); ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) { rs.next(); id = rs.getInt(1); }
                }
                sale.id = id;
                String prefijo = sale.comprobante.startsWith("F") ? "F001" : sale.comprobante.startsWith("T") ? "T001" : "B001";
                sale.folio = prefijo + "-" + String.format("%08d", id);
                try (PreparedStatement ps = c.prepareStatement("UPDATE ventas SET folio=? WHERE id=?")) {
                    ps.setString(1, sale.folio); ps.setInt(2, id); ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO venta_detalle(venta_id,producto_id,codigo,nombre,cantidad,precio,costo,importe) VALUES(?,?,?,?,?,?,?,?)");
                     PreparedStatement stock = c.prepareStatement(
                        "UPDATE productos SET stock=stock-? WHERE id=?")) {
                    for (SaleItem it : items) {
                        ps.setInt(1, id); ps.setInt(2, it.productoId); ps.setString(3, it.codigo);
                        ps.setString(4, it.nombre); ps.setDouble(5, it.cantidad);
                        ps.setDouble(6, it.precio); ps.setDouble(7, it.costo);
                        ps.setDouble(8, it.importe()); ps.executeUpdate();
                        stock.setDouble(1, it.cantidad); stock.setInt(2, it.productoId); stock.executeUpdate();
                    }
                }
                double efectivo = sale.credito ? sale.recibido
                        : ("EFECTIVO".equals(sale.metodo) ? sale.total : 0);
                if (efectivo > 0) cashMovement(c, "INGRESO", "Venta " + sale.folio, efectivo, sale.usuario);
                c.commit();
                return sale;
            } catch (SQLException e) { c.rollback(); throw e; }
            finally { c.setAutoCommit(true); }
        }
    }

    public static List<Sale> sales(String buscar, String desde, String hasta) throws SQLException {
        String sql = "SELECT v.*, COALESCE(cl.nombre,'PUBLICO GENERAL') AS cliente FROM ventas v " +
                     "LEFT JOIN clientes cl ON cl.id=v.cliente_id " +
                     "WHERE date(v.fecha) BETWEEN date(?) AND date(?) " +
                     "AND (v.folio LIKE ? OR cl.nombre LIKE ? OR v.usuario LIKE ?) ORDER BY v.id DESC LIMIT 500";
        List<Sale> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            String q = "%" + (buscar == null ? "" : buscar.trim()) + "%";
            ps.setString(1, desde); ps.setString(2, hasta);
            ps.setString(3, q); ps.setString(4, q); ps.setString(5, q);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(mapSale(rs)); }
        }
        return list;
    }
    public static List<SaleItem> saleItems(int ventaId) throws SQLException {
        List<SaleItem> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM venta_detalle WHERE venta_id=?")) {
            ps.setInt(1, ventaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SaleItem it = new SaleItem(); it.productoId = rs.getInt("producto_id");
                    it.codigo = rs.getString("codigo"); it.nombre = rs.getString("nombre");
                    it.cantidad = rs.getDouble("cantidad"); it.precio = rs.getDouble("precio");
                    it.costo = rs.getDouble("costo"); list.add(it);
                }
            }
        }
        return list;
    }
    /** Anula la venta y devuelve el stock al inventario. */
    public static void voidSale(Sale sale, String usuario) throws SQLException {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE ventas SET estado='ANULADA', saldo=0 WHERE id=? AND estado<>'ANULADA'")) {
                    ps.setInt(1, sale.id);
                    if (ps.executeUpdate() == 0) throw new SQLException("La venta ya esta anulada");
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE productos SET stock=stock+(SELECT cantidad FROM venta_detalle WHERE venta_id=? AND producto_id=productos.id) " +
                        "WHERE id IN (SELECT producto_id FROM venta_detalle WHERE venta_id=?)")) {
                    ps.setInt(1, sale.id); ps.setInt(2, sale.id); ps.executeUpdate();
                }
                if ("EFECTIVO".equals(sale.metodo) && !sale.credito)
                    cashMovement(c, "EGRESO", "Anulacion " + sale.folio, sale.total, usuario);
                c.commit();
            } catch (SQLException e) { c.rollback(); throw e; }
            finally { c.setAutoCommit(true); }
        }
    }
    private static Sale mapSale(ResultSet rs) throws SQLException {
        Sale s = new Sale(); s.id = rs.getInt("id"); s.folio = rs.getString("folio");
        s.fecha = rs.getString("fecha"); s.clienteId = rs.getInt("cliente_id");
        s.cliente = rs.getString("cliente"); s.usuario = rs.getString("usuario");
        s.comprobante = rs.getString("comprobante"); s.metodo = rs.getString("metodo_pago");
        s.subtotal = rs.getDouble("subtotal"); s.igv = rs.getDouble("igv");
        s.descuento = rs.getDouble("descuento"); s.total = rs.getDouble("total");
        s.recibido = rs.getDouble("recibido"); s.vuelto = rs.getDouble("vuelto");
        s.estado = rs.getString("estado"); s.credito = rs.getInt("es_credito") == 1;
        s.saldo = rs.getDouble("saldo");
        return s;
    }

    // ---------- Creditos ----------
    public static List<Sale> credits() throws SQLException {
        String sql = "SELECT v.*, COALESCE(cl.nombre,'PUBLICO GENERAL') AS cliente FROM ventas v " +
                     "LEFT JOIN clientes cl ON cl.id=v.cliente_id " +
                     "WHERE v.es_credito=1 AND v.saldo>0.001 AND v.estado='COMPLETADA' ORDER BY v.fecha";
        List<Sale> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapSale(rs));
        }
        return list;
    }
    public static void addCreditPayment(Sale sale, double monto, String metodo, String usuario) throws SQLException {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO credito_abonos(venta_id,fecha,monto,metodo,usuario) VALUES(?,?,?,?,?)")) {
                    ps.setInt(1, sale.id); ps.setString(2, now()); ps.setDouble(3, monto);
                    ps.setString(4, metodo); ps.setString(5, usuario); ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE ventas SET saldo=MAX(0, saldo-?) WHERE id=?")) {
                    ps.setDouble(1, monto); ps.setInt(2, sale.id); ps.executeUpdate();
                }
                if ("EFECTIVO".equals(metodo))
                    cashMovement(c, "INGRESO", "Abono credito " + sale.folio, monto, usuario);
                c.commit();
            } catch (SQLException e) { c.rollback(); throw e; }
            finally { c.setAutoCommit(true); }
        }
    }
    public static List<String[]> creditPayments(int ventaId) throws SQLException {
        List<String[]> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT fecha,monto,metodo,usuario FROM credito_abonos WHERE venta_id=? ORDER BY id")) {
            ps.setInt(1, ventaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(new String[]{ rs.getString(1),
                    String.format("%.2f", rs.getDouble(2)), rs.getString(3), rs.getString(4) });
            }
        }
        return list;
    }

    // ---------- Compras ----------
    public static int createPurchase(int proveedorId, String usuario, String nota,
                                     List<PurchaseItem> items, boolean pagarDeCaja) throws SQLException {
        double total = items.stream().mapToDouble(PurchaseItem::importe).sum();
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO compras(fecha,proveedor_id,usuario,total,nota) VALUES(?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, now());
                    if (proveedorId > 0) ps.setInt(2, proveedorId); else ps.setNull(2, Types.INTEGER);
                    ps.setString(3, usuario); ps.setDouble(4, total); ps.setString(5, nota);
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) { rs.next(); id = rs.getInt(1); }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO compra_detalle(compra_id,producto_id,codigo,nombre,cantidad,costo,importe) VALUES(?,?,?,?,?,?,?)");
                     PreparedStatement stock = c.prepareStatement(
                        "UPDATE productos SET stock=stock+?, precio_compra=? WHERE id=?")) {
                    for (PurchaseItem it : items) {
                        ps.setInt(1, id); ps.setInt(2, it.productoId); ps.setString(3, it.codigo);
                        ps.setString(4, it.nombre); ps.setDouble(5, it.cantidad);
                        ps.setDouble(6, it.costo); ps.setDouble(7, it.importe()); ps.executeUpdate();
                        stock.setDouble(1, it.cantidad); stock.setDouble(2, it.costo);
                        stock.setInt(3, it.productoId); stock.executeUpdate();
                    }
                }
                if (pagarDeCaja) cashMovement(c, "EGRESO", "Compra #" + id, total, usuario);
                c.commit();
                return id;
            } catch (SQLException e) { c.rollback(); throw e; }
            finally { c.setAutoCommit(true); }
        }
    }
    public static List<Purchase> purchases() throws SQLException {
        String sql = "SELECT co.*, COALESCE(p.nombre,'-') AS proveedor FROM compras co " +
                     "LEFT JOIN proveedores p ON p.id=co.proveedor_id ORDER BY co.id DESC LIMIT 200";
        List<Purchase> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Purchase p = new Purchase(); p.id = rs.getInt("id"); p.fecha = rs.getString("fecha");
                p.proveedorId = rs.getInt("proveedor_id"); p.proveedor = rs.getString("proveedor");
                p.usuario = rs.getString("usuario"); p.total = rs.getDouble("total");
                p.nota = rs.getString("nota"); list.add(p);
            }
        }
        return list;
    }

    // ---------- Caja ----------
    public static CashSession currentCash() throws SQLException {
        try (Connection c = Database.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                 "SELECT * FROM caja_sesiones WHERE estado='ABIERTA' ORDER BY id DESC LIMIT 1")) {
            return rs.next() ? mapCash(rs) : null;
        }
    }
    public static void openCash(double montoInicial, String usuario) throws SQLException {
        if (currentCash() != null) throw new SQLException("Ya hay una caja abierta");
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO caja_sesiones(apertura,usuario,monto_inicial,estado) VALUES(?,?,?,'ABIERTA')")) {
            ps.setString(1, now()); ps.setString(2, usuario); ps.setDouble(3, montoInicial);
            ps.executeUpdate();
        }
    }
    public static double cashExpected(int sesionId) throws SQLException {
        String sql = "SELECT s.monto_inicial + COALESCE(SUM(CASE WHEN m.tipo='INGRESO' THEN m.monto ELSE -m.monto END),0) " +
                     "FROM caja_sesiones s LEFT JOIN caja_movimientos m ON m.sesion_id=s.id WHERE s.id=?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, sesionId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getDouble(1) : 0; }
        }
    }
    public static void closeCash(CashSession s, double contado) throws SQLException {
        double esperado = cashExpected(s.id);
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE caja_sesiones SET cierre=?, monto_contado=?, esperado=?, diferencia=?, estado='CERRADA' WHERE id=?")) {
            ps.setString(1, now()); ps.setDouble(2, contado); ps.setDouble(3, esperado);
            ps.setDouble(4, contado - esperado); ps.setInt(5, s.id); ps.executeUpdate();
        }
    }
    public static void addCashMovement(String tipo, String concepto, double monto, String usuario) throws SQLException {
        try (Connection c = Database.getConnection()) { cashMovement(c, tipo, concepto, monto, usuario); }
    }
    private static void cashMovement(Connection c, String tipo, String concepto, double monto, String usuario) throws SQLException {
        Integer sesion = null;
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id FROM caja_sesiones WHERE estado='ABIERTA' ORDER BY id DESC LIMIT 1")) {
            if (rs.next()) sesion = rs.getInt(1);
        }
        if (sesion == null) return; // sin caja abierta no se registra movimiento
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO caja_movimientos(sesion_id,fecha,tipo,concepto,monto,usuario) VALUES(?,?,?,?,?,?)")) {
            ps.setInt(1, sesion); ps.setString(2, now()); ps.setString(3, tipo);
            ps.setString(4, concepto); ps.setDouble(5, monto); ps.setString(6, usuario);
            ps.executeUpdate();
        }
    }
    public static List<String[]> cashMovements(int sesionId) throws SQLException {
        List<String[]> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT fecha,tipo,concepto,monto,usuario FROM caja_movimientos WHERE sesion_id=? ORDER BY id")) {
            ps.setInt(1, sesionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(new String[]{ rs.getString(1), rs.getString(2), rs.getString(3),
                    String.format("%.2f", rs.getDouble(4)), rs.getString(5) });
            }
        }
        return list;
    }
    public static List<CashSession> cashHistory() throws SQLException {
        List<CashSession> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM caja_sesiones ORDER BY id DESC LIMIT 100")) {
            while (rs.next()) list.add(mapCash(rs));
        }
        return list;
    }
    private static CashSession mapCash(ResultSet rs) throws SQLException {
        CashSession s = new CashSession(); s.id = rs.getInt("id"); s.apertura = rs.getString("apertura");
        s.cierre = rs.getString("cierre"); s.usuario = rs.getString("usuario");
        s.montoInicial = rs.getDouble("monto_inicial"); s.montoContado = rs.getDouble("monto_contado");
        s.esperado = rs.getDouble("esperado"); s.diferencia = rs.getDouble("diferencia");
        s.estado = rs.getString("estado");
        return s;
    }

    // ---------- Reportes / Dashboard ----------
    public static double scalar(String sql) {
        try (Connection c = Database.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getDouble(1) : 0;
        } catch (Exception e) { return 0; }
    }
    public static List<String[]> salesByDay() throws SQLException {
        return queryRows("SELECT date(fecha), COUNT(*), SUM(total) FROM ventas " +
            "WHERE estado='COMPLETADA' AND date(fecha) >= date('now','-13 days') GROUP BY date(fecha) ORDER BY 1 DESC");
    }
    public static List<String[]> topProducts() throws SQLException {
        return queryRows("SELECT d.nombre, SUM(d.cantidad), SUM(d.importe), SUM(d.cantidad*(d.precio-d.costo)) " +
            "FROM venta_detalle d JOIN ventas v ON v.id=d.venta_id WHERE v.estado='COMPLETADA' " +
            "GROUP BY d.nombre ORDER BY SUM(d.importe) DESC LIMIT 15");
    }
    private static List<String[]> queryRows(String sql) throws SQLException {
        List<String[]> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            int cols = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                String[] row = new String[cols];
                for (int i = 1; i <= cols; i++) {
                    Object o = rs.getObject(i);
                    row[i-1] = o instanceof Number ? String.format("%.2f", ((Number)o).doubleValue())
                                                   : String.valueOf(o);
                }
                list.add(row);
            }
        }
        return list;
    }
}
