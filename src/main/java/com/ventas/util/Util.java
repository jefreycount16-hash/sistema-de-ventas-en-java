package com.ventas.util;

import com.ventas.db.*;
import com.ventas.model.Models.*;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.print.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;
import java.util.Map;

/** Utilidades de interfaz: formatos, dialogos, formularios, ticket y exportacion CSV. */
public final class Util {
    private Util() {}

    public static String money(double v) { return Repo.config("moneda","S/") + " " + String.format("%,.2f", v); }
    public static String num(double v) {
        return v == Math.rint(v) ? String.format("%.0f", v) : String.format("%.2f", v);
    }
    public static double parse(String s) {
        if (s == null) return 0;
        try { return Double.parseDouble(s.trim().replace(",", ".")); } catch (Exception e) { return 0; }
    }
    public static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Sistema de Ventas", JOptionPane.INFORMATION_MESSAGE);
    }
    public static void error(Component parent, Object e) {
        String msg = e instanceof Exception ? ((Exception)e).getMessage() : String.valueOf(e);
        JOptionPane.showMessageDialog(parent, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
    public static boolean confirm(Component parent, String msg) {
        return JOptionPane.showConfirmDialog(parent, msg, "Confirmar",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }
    /** Pide el PIN de eliminacion configurado (por defecto 2024, como en el video). */
    public static boolean askPin(Component parent) {
        JPasswordField pf = new JPasswordField();
        int r = JOptionPane.showConfirmDialog(parent, pf, "PIN de eliminacion",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) return false;
        boolean ok = new String(pf.getPassword()).equals(Repo.config("pin_eliminacion","2024"));
        if (!ok) error(parent, "PIN incorrecto");
        return ok;
    }

    /** Formulario generico: devuelve los valores o null si se cancela. */
    public static String[] form(Component parent, String titulo, String[] etiquetas, String[] valores) {
        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        JTextField[] fields = new JTextField[etiquetas.length];
        for (int i = 0; i < etiquetas.length; i++) {
            panel.add(new JLabel(etiquetas[i]));
            fields[i] = etiquetas[i].toLowerCase().contains("clave")
                    ? new JPasswordField(valores[i]) : new JTextField(valores[i], 22);
            panel.add(fields[i]);
        }
        int r = JOptionPane.showConfirmDialog(parent, panel, titulo,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) return null;
        String[] out = new String[etiquetas.length];
        for (int i = 0; i < out.length; i++) out[i] = fields[i].getText().trim();
        return out;
    }

    public static DefaultTableModel model(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }
    public static JTable table(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setRowHeight(26);
        t.setFont(new Font("SansSerif", Font.PLAIN, 13));
        t.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        t.getTableHeader().setBackground(new Color(27, 42, 74));
        t.getTableHeader().setForeground(Color.WHITE);
        t.setSelectionBackground(new Color(209, 231, 255));
        t.setAutoCreateRowSorter(true);
        return t;
    }

    // ---------- Ticket ----------
    public static String ticketText(Sale s, List<SaleItem> items) {
        Map<String,String> cfg = Map.of();
        try { cfg = Repo.config(); } catch (Exception ignored) {}
        StringBuilder sb = new StringBuilder();
        sb.append(center(cfg.getOrDefault("empresa","MI NEGOCIO"))).append("\n");
        sb.append(center("RUC: " + cfg.getOrDefault("ruc",""))).append("\n");
        sb.append(center(cfg.getOrDefault("direccion",""))).append("\n");
        sb.append(center("Tel: " + cfg.getOrDefault("telefono",""))).append("\n");
        sb.append("----------------------------------------\n");
        sb.append(center(s.comprobante + "  " + s.folio)).append("\n");
        sb.append("Fecha   : ").append(s.fecha).append("\n");
        sb.append("Cliente : ").append(s.cliente == null ? "PUBLICO GENERAL" : s.cliente).append("\n");
        sb.append("Cajero  : ").append(s.usuario).append("\n");
        sb.append("----------------------------------------\n");
        for (SaleItem it : items) {
            sb.append(it.nombre).append("\n");
            sb.append(String.format("  %s x %.2f %18.2f%n", num(it.cantidad), it.precio, it.importe()));
        }
        sb.append("----------------------------------------\n");
        if (s.descuento > 0) sb.append(String.format("Descuento %28.2f%n", -s.descuento));
        sb.append(String.format("Op. gravada %26.2f%n", s.subtotal));
        sb.append(String.format("IGV %34.2f%n", s.igv));
        sb.append(String.format("TOTAL %32.2f%n", s.total));
        sb.append("Pago: ").append(s.metodo).append(s.credito ? " (CREDITO)" : "").append("\n");
        sb.append(String.format("Recibido %29.2f%n", s.recibido));
        if (s.vuelto > 0) sb.append(String.format("Vuelto %31.2f%n", s.vuelto));
        if (s.saldo > 0)  sb.append(String.format("Saldo por pagar %22.2f%n", s.saldo));
        sb.append("----------------------------------------\n");
        sb.append(center("Gracias por su compra")).append("\n");
        return sb.toString();
    }
    private static String center(String s) {
        if (s == null) s = "";
        if (s.length() >= 40) return s.substring(0, 40);
        int pad = (40 - s.length()) / 2;
        return " ".repeat(pad) + s;
    }
    /** Guarda el ticket en tickets/ y lo muestra con opcion de imprimir. */
    public static void showTicket(Component parent, Sale s, List<SaleItem> items) {
        String text = ticketText(s, items);
        try {
            Path dir = Database.appDir().resolve("tickets");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve(s.folio + ".txt"), text, StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
        JTextArea area = new JTextArea(text, 28, 42);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));
        area.setEditable(false);
        Object[] opciones = {"Imprimir", "Cerrar"};
        int r = JOptionPane.showOptionDialog(parent, new JScrollPane(area), "Ticket " + s.folio,
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, opciones, opciones[1]);
        if (r == 0) printText(parent, text);
    }
    public static void printText(Component parent, String text) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setPrintable((g, pf, page) -> {
            if (page > 0) return Printable.NO_SUCH_PAGE;
            Graphics2D g2 = (Graphics2D) g;
            g2.translate(pf.getImageableX(), pf.getImageableY());
            g2.setFont(new Font("Monospaced", Font.PLAIN, 9));
            int y = 12;
            for (String line : text.split("\n")) { g2.drawString(line, 0, y); y += 11; }
            return Printable.PAGE_EXISTS;
        });
        try { if (job.printDialog()) job.print(); }
        catch (Exception e) { error(parent, e); }
    }

    // ---------- CSV (se abre en Excel) ----------
    public static void exportCsv(Component parent, String nombre, String[] columnas, List<String[]> filas) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(nombre));
        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;
        try (BufferedWriter bw = Files.newBufferedWriter(fc.getSelectedFile().toPath(), StandardCharsets.UTF_8)) {
            bw.write("\uFEFF"); // BOM para que Excel lea bien las tildes
            bw.write(String.join(";", columnas)); bw.newLine();
            for (String[] f : filas) {
                for (int i = 0; i < f.length; i++) {
                    if (i > 0) bw.write(";");
                    bw.write("\"" + String.valueOf(f[i]).replace("\"", "\"\"") + "\"");
                }
                bw.newLine();
            }
            info(parent, "Archivo exportado:\n" + fc.getSelectedFile().getAbsolutePath());
        } catch (Exception e) { error(parent, e); }
    }
}
