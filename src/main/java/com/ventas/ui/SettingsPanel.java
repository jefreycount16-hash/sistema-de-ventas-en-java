package com.ventas.ui;

import com.ventas.db.*;
import com.ventas.util.Util;
import javax.swing.*;
import java.awt.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Datos de la empresa, IGV, PIN, codigo de registro y copia de seguridad. */
public class SettingsPanel extends JPanel implements Theme.Refreshable {
    private final Map<String, JTextField> fields = new LinkedHashMap<>();
    private static final String[][] CAMPOS = {
        {"empresa", "Nombre de la empresa"}, {"ruc", "RUC"},
        {"direccion", "Direccion"}, {"telefono", "Telefono"},
        {"igv", "IGV %"}, {"moneda", "Simbolo de moneda"},
        {"pin_eliminacion", "PIN de eliminacion"}, {"codigo_registro", "Codigo de registro de usuarios"}
    };

    public SettingsPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        add(Theme.title("Configuracion"), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.setBackground(Theme.CARD);
        form.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(226, 232, 240)),
            BorderFactory.createEmptyBorder(18, 20, 18, 20)));
        for (String[] c : CAMPOS) {
            form.add(new JLabel(c[1]));
            JTextField f = new JTextField(26);
            fields.put(c[0], f);
            form.add(f);
        }
        JPanel wrap = new JPanel(new BorderLayout(0, 12));
        wrap.setOpaque(false);
        wrap.add(form, BorderLayout.NORTH);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        JButton guardar = Theme.button("Guardar cambios", Theme.GREEN);
        JButton backup = Theme.button("Copia de seguridad de la BD", Theme.NAVY);
        JButton carpeta = Theme.button("Abrir carpeta de datos", Theme.AMBER);
        btns.add(guardar); btns.add(backup); btns.add(carpeta);
        wrap.add(btns, BorderLayout.CENTER);

        JLabel info = new JLabel("Base de datos SQLite: " + Database.dbFile().toAbsolutePath());
        info.setForeground(new Color(100, 116, 139));
        wrap.add(info, BorderLayout.SOUTH);
        add(wrap, BorderLayout.CENTER);

        guardar.addActionListener(e -> {
            try {
                Map<String,String> values = new HashMap<>();
                fields.forEach((k, f) -> values.put(k, f.getText().trim()));
                Repo.saveConfig(values);
                Util.info(this, "Configuracion guardada");
            } catch (Exception ex) { Util.error(this, ex); }
        });
        backup.addActionListener(e -> {
            try {
                Path dir = Database.appDir().resolve("backups");
                Files.createDirectories(dir);
                String nombre = "ventas-" + LocalDateTime.now()
                        .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".db";
                Files.copy(Database.dbFile(), dir.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
                Util.info(this, "Copia creada:\n" + dir.resolve(nombre).toAbsolutePath());
            } catch (Exception ex) { Util.error(this, ex); }
        });
        carpeta.addActionListener(e -> {
            try { Desktop.getDesktop().open(Database.dataDir().toFile()); }
            catch (Exception ex) { Util.error(this, ex); }
        });
        refresh();
    }

    @Override public void refresh() {
        try {
            Map<String,String> cfg = Repo.config();
            fields.forEach((k, f) -> f.setText(cfg.getOrDefault(k, "")));
        } catch (Exception e) { Util.error(this, e); }
    }
}
