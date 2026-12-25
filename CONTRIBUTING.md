# Cómo contribuir

¡Gracias por tu interés en mejorar el Sistema de Ventas en Java!

## Reportar un problema

1. Revisa los [issues](../../issues) existentes para no duplicar reportes.
2. Usa la plantilla **Reporte de error** e indica:
   - Versión de Java (`java -version`) y sistema operativo.
   - Pasos exactos para reproducirlo.
   - Comportamiento esperado vs. obtenido.
   - Capturas de pantalla o logs si aplica.

## Sugerir una mejora

Abre un issue con la plantilla **Sugerencia de funcionalidad** y describe el
caso de uso y cómo beneficia al punto de venta.

## Enviar cambios

1. Haz un fork del proyecto y crea una rama descriptiva: `git checkout -b feature/mi-mejora`.
2. Mantén el estilo del código existente (Java 17, Swing, paquetes `com.ventas.*`).
3. Verifica que compile antes de enviar:
   - **Windows:** `COMPILAR.bat`
   - **Linux/Mac:** `./compilar.sh`
   - **Maven:** `mvn package` (requiere Java 17 y Maven)
4. No subas archivos generados ni datos personales: `runtime/`, `dist/`,
   `instalador/`, `lib/*.jar`, `target/`, `out/`, `data/`, `backups/`,
   `tickets/` ni `*.db` (ver `.gitignore`).
5. Abre un Pull Request usando la plantilla y describe qué cambiaste y cómo lo probaste.

## Mapa rápido del código

| Quieres cambiar... | Archivo |
|---|---|
| Esquema de la base de datos | `src/main/java/com/ventas/db/Database.java` |
| Consultas SQL | `src/main/java/com/ventas/db/Repo.java` |
| Modelos de datos | `src/main/java/com/ventas/model/Models.java` |
| Pantallas / módulos | `src/main/java/com/ventas/ui/*Panel.java` |
| Colores y estilos | `src/main/java/com/ventas/ui/Theme.java` |
| Formatos, ticket y CSV | `src/main/java/com/ventas/util/Util.java` |
| Verificación e instalación de requisitos | `requisitos.ps1` |

## Código de conducta

Trata a los demás con respeto. Se desalientan comentarios ofensivos,
discriminatorios o que no aporten al proyecto.
