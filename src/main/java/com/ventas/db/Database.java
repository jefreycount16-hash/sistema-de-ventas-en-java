package com.ventas.db;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.sql.*;
import java.util.Properties;
import java.util.logging.*;

/**
 * Conexion a SQLite y creacion automatica de la base de datos.
 *
 * El driver JDBC de SQLite (org.xerial:sqlite-jdbc) se busca en la carpeta lib/.
 * Si no existe, se descarga automaticamente de Maven Central la primera vez
 * (solo esa vez se necesita internet); despues el sistema trabaja 100% offline
 * con el archivo local data/ventas.db
 */
public final class Database {
    private Database() {}

    public static final String SQLITE_VERSION = "3.46.1.3";
    public static final String SLF4J_VERSION = "2.0.13";
    private static final String SQLITE_URL =
        "https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/" + SQLITE_VERSION +
        "/sqlite-jdbc-" + SQLITE_VERSION + ".jar";
    private static final String SLF4J_URL =
        "https://repo1.maven.org/maven2/org/slf4j/slf4j-api/" + SLF4J_VERSION +
        "/slf4j-api-" + SLF4J_VERSION + ".jar";

    /** Carpeta donde esta el .jar (o la carpeta de trabajo si se ejecuta desde el IDE). */
    public static Path appDir() {
        try {
            Path p = Paths.get(Database.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            if (Files.isRegularFile(p) && p.getParent() != null) return p.getParent();
        } catch (Exception ignored) {}
        return Paths.get(System.getProperty("user.dir"));
    }

    /** Carpeta de datos escribible: <app>/data y, si no se puede escribir, ~/SistemaVentas/data */
    public static Path dataDir() {
        Path local = appDir().resolve("data");
        try {
            Files.createDirectories(local);
            Path test = local.resolve(".write-test");
            Files.write(test, new byte[]{1}); Files.deleteIfExists(test);
            return local;
        } catch (Exception e) {
            Path home = Paths.get(System.getProperty("user.home"), "SistemaVentas", "data");
            try { Files.createDirectories(home); } catch (Exception ignored) {}
            return home;
        }
    }

    public static Path dbFile() { return dataDir().resolve("ventas.db"); }
    public static Path libDir() {
        Path lib = appDir().resolve("lib");
        try { Files.createDirectories(lib); } catch (Exception ignored) {}
        return lib;
    }

    /** Garantiza que el driver SQLite este cargado; lo descarga si falta. */
    public static void ensureDriver() throws Exception {
        try { Class.forName("org.sqlite.JDBC"); return; } catch (ClassNotFoundException ignored) {}

        Path sqliteJar = libDir().resolve("sqlite-jdbc.jar");
        Path slf4jJar  = libDir().resolve("slf4j-api.jar");
        if (!Files.exists(sqliteJar)) download(SQLITE_URL, sqliteJar);
        if (!Files.exists(slf4jJar))  download(SLF4J_URL, slf4jJar);

        URLClassLoader loader = new URLClassLoader(
            new URL[]{ sqliteJar.toUri().toURL(), slf4jJar.toUri().toURL() },
            Database.class.getClassLoader());
        Class<?> clazz = Class.forName("org.sqlite.JDBC", true, loader);
        Driver driver = (Driver) clazz.getDeclaredConstructor().newInstance();
        DriverManager.registerDriver(new DriverShim(driver));
    }

    private static void download(String url, Path dest) throws Exception {
        System.out.println("Descargando " + dest.getFileName() + " ...");
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setInstanceFollowRedirects(true);
        con.setRequestProperty("User-Agent", "SistemaVentasJava/1.0");
        con.setConnectTimeout(20000); con.setReadTimeout(60000);
        Path tmp = dest.resolveSibling(dest.getFileName() + ".tmp");
        try (InputStream in = con.getInputStream()) {
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
        }
        Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("OK: " + dest);
    }

    /** DriverManager ignora drivers de otro ClassLoader; este puente lo resuelve. */
    private static class DriverShim implements Driver {
        private final Driver delegate;
        DriverShim(Driver d) { this.delegate = d; }
        public Connection connect(String url, Properties info) throws SQLException { return delegate.connect(url, info); }
        public boolean acceptsURL(String url) throws SQLException { return delegate.acceptsURL(url); }
        public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) throws SQLException { return delegate.getPropertyInfo(url, info); }
        public int getMajorVersion() { return delegate.getMajorVersion(); }
        public int getMinorVersion() { return delegate.getMinorVersion(); }
        public boolean jdbcCompliant() { return delegate.jdbcCompliant(); }
        public Logger getParentLogger() throws SQLFeatureNotSupportedException { return delegate.getParentLogger(); }
    }

    public static Connection getConnection() throws SQLException {
        Connection c = DriverManager.getConnection("jdbc:sqlite:" + dbFile().toAbsolutePath());
        try (Statement st = c.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            st.execute("PRAGMA busy_timeout = 5000");
        }
        return c;
    }

    public static String hash(String text) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(text.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    /** Crea tablas y datos iniciales si la base de datos es nueva. */
    public static void init() throws SQLException {
        String[] ddl = {
            "CREATE TABLE IF NOT EXISTS usuarios(id INTEGER PRIMARY KEY AUTOINCREMENT, usuario TEXT UNIQUE NOT NULL, clave_hash TEXT NOT NULL, nombre TEXT, rol TEXT DEFAULT 'Cajero', activo INTEGER DEFAULT 1)",
            "CREATE TABLE IF NOT EXISTS config(clave TEXT PRIMARY KEY, valor TEXT)",
            "CREATE TABLE IF NOT EXISTS categorias(id INTEGER PRIMARY KEY AUTOINCREMENT, nombre TEXT UNIQUE NOT NULL)",
            "CREATE TABLE IF NOT EXISTS productos(id INTEGER PRIMARY KEY AUTOINCREMENT, codigo TEXT UNIQUE NOT NULL, nombre TEXT NOT NULL, categoria TEXT DEFAULT 'General', precio_compra REAL DEFAULT 0, precio_venta REAL DEFAULT 0, precio_mayor REAL DEFAULT 0, stock REAL DEFAULT 0, stock_min REAL DEFAULT 5, unidad TEXT DEFAULT 'UND', activo INTEGER DEFAULT 1)",
            "CREATE TABLE IF NOT EXISTS clientes(id INTEGER PRIMARY KEY AUTOINCREMENT, documento TEXT, nombre TEXT NOT NULL, telefono TEXT, direccion TEXT, email TEXT, limite_credito REAL DEFAULT 0)",
            "CREATE TABLE IF NOT EXISTS proveedores(id INTEGER PRIMARY KEY AUTOINCREMENT, ruc TEXT, nombre TEXT NOT NULL, contacto TEXT, telefono TEXT, direccion TEXT, email TEXT)",
            "CREATE TABLE IF NOT EXISTS ventas(id INTEGER PRIMARY KEY AUTOINCREMENT, folio TEXT UNIQUE, fecha TEXT NOT NULL, cliente_id INTEGER REFERENCES clientes(id), usuario TEXT, comprobante TEXT DEFAULT 'BOLETA', metodo_pago TEXT DEFAULT 'EFECTIVO', subtotal REAL DEFAULT 0, igv REAL DEFAULT 0, descuento REAL DEFAULT 0, total REAL DEFAULT 0, recibido REAL DEFAULT 0, vuelto REAL DEFAULT 0, estado TEXT DEFAULT 'COMPLETADA', es_credito INTEGER DEFAULT 0, saldo REAL DEFAULT 0)",
            "CREATE TABLE IF NOT EXISTS venta_detalle(id INTEGER PRIMARY KEY AUTOINCREMENT, venta_id INTEGER NOT NULL REFERENCES ventas(id), producto_id INTEGER, codigo TEXT, nombre TEXT, cantidad REAL, precio REAL, costo REAL, importe REAL)",
            "CREATE TABLE IF NOT EXISTS compras(id INTEGER PRIMARY KEY AUTOINCREMENT, fecha TEXT NOT NULL, proveedor_id INTEGER REFERENCES proveedores(id), usuario TEXT, total REAL DEFAULT 0, nota TEXT)",
            "CREATE TABLE IF NOT EXISTS compra_detalle(id INTEGER PRIMARY KEY AUTOINCREMENT, compra_id INTEGER NOT NULL REFERENCES compras(id), producto_id INTEGER, codigo TEXT, nombre TEXT, cantidad REAL, costo REAL, importe REAL)",
            "CREATE TABLE IF NOT EXISTS credito_abonos(id INTEGER PRIMARY KEY AUTOINCREMENT, venta_id INTEGER NOT NULL REFERENCES ventas(id), fecha TEXT NOT NULL, monto REAL, metodo TEXT, usuario TEXT)",
            "CREATE TABLE IF NOT EXISTS caja_sesiones(id INTEGER PRIMARY KEY AUTOINCREMENT, apertura TEXT, cierre TEXT, usuario TEXT, monto_inicial REAL DEFAULT 0, monto_contado REAL DEFAULT 0, esperado REAL DEFAULT 0, diferencia REAL DEFAULT 0, estado TEXT DEFAULT 'ABIERTA')",
            "CREATE TABLE IF NOT EXISTS caja_movimientos(id INTEGER PRIMARY KEY AUTOINCREMENT, sesion_id INTEGER REFERENCES caja_sesiones(id), fecha TEXT, tipo TEXT, concepto TEXT, monto REAL, usuario TEXT)"
        };
        try (Connection c = getConnection(); Statement st = c.createStatement()) {
            for (String sql : ddl) st.execute(sql);
        }
        seed();
    }

    private static void seed() throws SQLException {
        try (Connection c = getConnection()) {
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM usuarios")) {
                if (rs.next() && rs.getInt(1) > 0) return; // ya inicializada
            }
            c.setAutoCommit(false);
            try {
                exec(c, "INSERT INTO usuarios(usuario,clave_hash,nombre,rol) VALUES(?,?,?,?)",
                     "Admin", hash("admin"), "Administrador", "Admin");
                exec(c, "INSERT INTO usuarios(usuario,clave_hash,nombre,rol) VALUES(?,?,?,?)",
                     "cajero", hash("cajero123"), "Cajero de ejemplo", "Cajero");

                String[][] cfg = {
                    {"empresa", "MI NEGOCIO"}, {"ruc", "20123456789"},
                    {"direccion", "Av. Principal 123, Ayacucho"}, {"telefono", "999 888 777"},
                    {"igv", "18"}, {"pin_eliminacion", "2024"}, {"codigo_registro", "1234"},
                    {"moneda", "S/"}
                };
                for (String[] kv : cfg)
                    exec(c, "INSERT OR IGNORE INTO config(clave,valor) VALUES(?,?)", kv[0], kv[1]);

                for (String cat : new String[]{"Bebidas","Abarrotes","Lacteos","Panaderia","Limpieza","Snacks","General"})
                    exec(c, "INSERT OR IGNORE INTO categorias(nombre) VALUES(?)", cat);

                // codigo, nombre, categoria, compra, venta, mayor, stock, stockMin, unidad
                Object[][] prod = {
                    {"7750182000011","Inca Kola 500 ml","Bebidas",1.80,2.50,2.20,48,12,"UND"},
                    {"7750182000028","Coca Cola 500 ml","Bebidas",1.90,2.50,2.20,36,12,"UND"},
                    {"7750182000035","Agua San Luis 625 ml","Bebidas",0.90,1.50,1.20,60,12,"UND"},
                    {"7750182000042","Leche Gloria evaporada 400 g","Lacteos",3.60,4.50,4.10,24,6,"UND"},
                    {"7750182000059","Arroz extra x kg","Abarrotes",3.20,4.00,3.70,80,10,"KG"},
                    {"7750182000066","Azucar rubia x kg","Abarrotes",3.00,3.80,3.50,50,10,"KG"},
                    {"7750182000073","Aceite Primor 1 L","Abarrotes",8.50,10.50,9.80,18,6,"UND"},
                    {"7750182000080","Fideos Don Vittorio 500 g","Abarrotes",2.40,3.20,2.90,30,8,"UND"},
                    {"7750182000097","Atun Florida en aceite","Abarrotes",4.20,5.50,5.00,24,6,"UND"},
                    {"7750182000103","Pan frances","Panaderia",0.20,0.40,0.30,100,20,"UND"},
                    {"7750182000110","Galletas Soda Field","Snacks",0.70,1.00,0.85,72,12,"UND"},
                    {"7750182000127","Detergente Ariel 800 g","Limpieza",7.80,9.50,8.90,4,6,"UND"}
                };
                for (Object[] p : prod)
                    exec(c, "INSERT INTO productos(codigo,nombre,categoria,precio_compra,precio_venta,precio_mayor,stock,stock_min,unidad) VALUES(?,?,?,?,?,?,?,?,?)", p);

                exec(c, "INSERT INTO clientes(documento,nombre,telefono,direccion,limite_credito) VALUES(?,?,?,?,?)",
                     "00000000","PUBLICO GENERAL","","",0);
                exec(c, "INSERT INTO clientes(documento,nombre,telefono,direccion,limite_credito) VALUES(?,?,?,?,?)",
                     "45678901","Maria Quispe Flores","966111222","Jr. Lima 450, Ayacucho",500);
                exec(c, "INSERT INTO clientes(documento,nombre,telefono,direccion,limite_credito) VALUES(?,?,?,?,?)",
                     "20100070970","Bodega Don Pepe EIRL","966333444","Av. Mariscal Caceres 890",1000);

                exec(c, "INSERT INTO proveedores(ruc,nombre,contacto,telefono,direccion) VALUES(?,?,?,?,?)",
                     "20512345671","Distribuidora Andina SAC","Luis Torres","966555666","Parque Industrial Mz. B");
                exec(c, "INSERT INTO proveedores(ruc,nombre,contacto,telefono,direccion) VALUES(?,?,?,?,?)",
                     "20498765432","Comercial Huamanga EIRL","Ana Rojas","966777888","Mercado Nery Garcia Puesto 12");
                c.commit();
            } catch (SQLException e) { c.rollback(); throw e; }
            finally { c.setAutoCommit(true); }
        }
    }

    private static void exec(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        }
    }
}
