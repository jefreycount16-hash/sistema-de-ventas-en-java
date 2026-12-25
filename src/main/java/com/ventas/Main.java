package com.ventas;

import com.ventas.db.Database;
import com.ventas.ui.LoginFrame;
import javax.swing.*;
import java.awt.*;

/**
 * Punto de entrada.
 * 1) Descarga el driver SQLite si falta (solo la primera vez).
 * 2) Crea la base de datos y los datos iniciales si no existen.
 * 3) Muestra el login (Admin / admin).
 */
public class Main {
    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--verificar")) {
            System.out.println("Sistema de Ventas Java + SQLite v1.0");
            System.out.println("Java: " + System.getProperty("java.version"));
            System.out.println("Carpeta: " + Database.appDir().toAbsolutePath());
            System.out.println("Base de datos: " + Database.dbFile().toAbsolutePath());
            return;
        }
        SwingUtilities.invokeLater(() -> {
            JFrame loading = new JFrame("Sistema de Ventas");
            JLabel label = new JLabel("Preparando el sistema, un momento...",
                    SwingConstants.CENTER);
            label.setFont(new Font("SansSerif", Font.BOLD, 15));
            loading.add(label);
            loading.setSize(420, 140);
            loading.setLocationRelativeTo(null);
            loading.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            loading.setVisible(true);

            new Thread(() -> {
                try {
                    Database.ensureDriver();
                    Database.init();
                    SwingUtilities.invokeLater(() -> {
                        loading.dispose();
                        new LoginFrame().setVisible(true);
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                    SwingUtilities.invokeLater(() -> {
                        loading.dispose();
                        JOptionPane.showMessageDialog(null,
                            "No se pudo iniciar el sistema.\n\n" + e.getMessage() +
                            "\n\nLa primera vez se necesita internet para descargar el driver SQLite" +
                            "\na la carpeta lib/. Verifique su conexion y vuelva a abrir EJECUTAR.bat",
                            "Error de inicio", JOptionPane.ERROR_MESSAGE);
                        System.exit(1);
                    });
                }
            }).start();
        });
    }
}
