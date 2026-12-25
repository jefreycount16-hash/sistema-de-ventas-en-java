package com.ventas.model;

/** Modelos simples del sistema (POJO con campos publicos para facilitar su uso en Swing). */
public final class Models {
    private Models() {}

    public static class User {
        public int id; public String usuario, nombre, rol; public boolean activo;
    }
    public static class Product {
        public int id; public String codigo, nombre, categoria, unidad;
        public double precioCompra, precioVenta, precioMayor, stock, stockMin;
    }
    public static class Client {
        public int id; public String documento, nombre, telefono, direccion, email;
        public double limiteCredito;
    }
    public static class Supplier {
        public int id; public String ruc, nombre, contacto, telefono, direccion, email;
    }
    public static class Sale {
        public int id, clienteId; public String folio, fecha, cliente, usuario, comprobante, metodo, estado;
        public double subtotal, igv, descuento, total, recibido, vuelto, saldo; public boolean credito;
    }
    public static class SaleItem {
        public int productoId; public String codigo, nombre;
        public double cantidad, precio, costo;
        public double importe() { return cantidad * precio; }
    }
    public static class Purchase {
        public int id, proveedorId; public String fecha, proveedor, usuario, nota; public double total;
    }
    public static class PurchaseItem {
        public int productoId; public String codigo, nombre; public double cantidad, costo;
        public double importe() { return cantidad * costo; }
    }
    public static class CashSession {
        public int id; public String apertura, cierre, usuario, estado;
        public double montoInicial, montoContado, esperado, diferencia;
    }
}
