# Sistema de Ventas en Java + SQLite

[![Build Java](https://github.com/jefreycount16-hash/sistema-de-ventas-en-java/actions/workflows/build.yml/badge.svg)](https://github.com/jefreycount16-hash/sistema-de-ventas-en-java/actions/workflows/build.yml)
![Java 17](https://img.shields.io/badge/Java-17-orange)
![SQLite](https://img.shields.io/badge/SQLite-local-blue)
![Licencia: MIT](https://img.shields.io/badge/Licencia-MIT-green)

Clon funcional del punto de venta mostrado en el video
(https://www.youtube.com/watch?v=2AnPOhI4JOA - TkPOS), desarrollado en
**Java 17 con interfaz grafica Swing** y base de datos **SQLite** local.
Sin licencias ni pagos mensuales: todo queda en tu computadora.

## Descargar el .exe (listo para usar, sin instalar Java)

| Archivo | Descripcion | Descarga directa |
|---|---|---|
| **Instalador** (recomendado) | Instala el programa con acceso directo en Windows | [SistemaVentas-Instalador.exe](https://github.com/jefreycount16-hash/sistema-de-ventas-en-java/releases/latest/download/SistemaVentas-Instalador.exe) (61 MB) |
| **Portable** | Descomprima y abra `SistemaVentas.exe`; no instala nada | [SistemaVentas-Portable.zip](https://github.com/jefreycount16-hash/sistema-de-ventas-en-java/releases/latest/download/SistemaVentas-Portable.zip) (60 MB) |

Ambos incluyen Java 17 y el driver SQLite. Ingrese con **Admin / admin**
(cambie las credenciales en Configuracion antes de usar datos reales).
Tambien puede ver todas las versiones en [Releases](../../releases).

## Contenido

- [Descargar el .exe](#descargar-el-exe-listo-para-usar-sin-instalar-java)
- [Como ejecutarlo](#como-ejecutarlo-automatico)
- [Crear el .exe](#crear-el-exe)
- [Ejecutar el .exe](#ejecutar-el-exe)
- [Requisitos previos](#requisitos-previos-automatico-o-manual)
- [Modulos](#modulos-como-el-sistema-del-video)
- [Estructura del repositorio](#estructura-del-repositorio)
- [Estructura del codigo fuente](#estructura-del-codigo-fuente)
- [Como mejorarlo](#como-mejorarlo)
- [Base de datos](#base-de-datos)
- [Seguridad](#seguridad)
- [Contribuir y licencia](#contribuir-y-licencia)

## Como ejecutarlo (automatico)

1. Doble clic en **`INICIAR.bat`** o **`EJECUTAR.bat`** (Windows), o `./EJECUTAR.sh` (Linux/Mac).
2. Si falta Java o el driver SQLite, el sistema pregunta si lo instala
   automaticamente o manualmente (ver seccion de requisitos). Despues
   de esa primera vez funciona 100% sin internet.
3. La base de datos se crea sola en `data/ventas.db` con productos, clientes
   y proveedores de ejemplo.
4. Ingresa con **Admin / admin** (o cajero / cajero123).

## Crear el .exe desde el codigo fuente

Si prefieres generarlo tu mismo (o despues de hacer cambios), doble clic en
**`CREAR_EXE.bat`**: compila y genera `dist/SistemaVentas/SistemaVentas.exe`
con Java incluido (funciona en PCs sin Java). Si tienes WiX Toolset, tambien
crea el instalador en `instalador/`. Para abrirlo con verificacion de
requisitos use **`EJECUTAR_EXE.bat`**.

## Ejecutar el .exe

Doble clic en **`EJECUTAR_EXE.bat`**: verifica que exista
`dist/SistemaVentas/SistemaVentas.exe` (o la instalacion en `Program Files`),
junto con sus carpetas `app\` y `runtime\`, y que este el Visual C++ Runtime
x64. Si falta algo, pregunta que hacer:

```
FALTA UN REQUISITO PREVIO: SistemaVentas.exe (ejecutable portable)
  [1] Instalar AUTOMATICAMENTE (recomendado)
  [2] Instalar MANUALMENTE (se abre la pagina oficial)
  [3] Cancelar
```

- **[1] Automatico:** verifica JDK 17 + driver SQLite y genera el `.exe`
  portable, o descarga e instala el Visual C++ Runtime x64 segun corresponda.
- **[2] Manual:** abre la pagina oficial o muestra los pasos para copiar la
  carpeta completa / instalar el requisito, y vuelve a verificar al presionar ENTER.

Al terminar la verificacion, abre `SistemaVentas.exe` automaticamente.

## Requisitos previos: automatico o manual

`INICIAR.bat`, `EJECUTAR.bat`, `EJECUTAR_EXE.bat`, `COMPILAR.bat` y
`CREAR_EXE.bat` verifican antes de actuar si existen los requisitos. Si falta
alguno, preguntan:

```
FALTA UN REQUISITO PREVIO: JDK 17 o superior (javac, jar y jpackage)
  [1] Instalar AUTOMATICAMENTE (recomendado)
  [2] Instalar MANUALMENTE (se abre la pagina oficial)
  [3] Cancelar
```

| Requisito | Automatico | Manual |
|---|---|---|
| Java 17 (ejecutar) | Descarga Temurin JRE 17 portable a `runtime/` | Abre adoptium.net y espera para reverificar |
| JDK 17 (compilar / crear .exe) | Descarga Temurin JDK 17 portable a `runtime/` | Abre adoptium.net y espera para reverificar |
| Driver SQLite | Descarga los .jar de Maven Central a `lib/` | Abre la pagina de descarga y la carpeta `lib/` |
| WiX Toolset (solo instalador) | `winget install WiXToolset.WiXToolset` | Abre wixtoolset.org; tambien se puede **omitir** |
| SistemaVentas.jar | Lo compila desde el codigo fuente | Indica ejecutar COMPILAR.bat |
| SistemaVentas.exe (al abrirlo) | Verifica y genera el `.exe` portable completo | Indica ejecutar CREAR_EXE.bat o copiar la carpeta completa |
| Visual C++ Runtime x64 (para el .exe) | Descarga e instala `vc_redist.x64.exe` | Abre la pagina de Microsoft y espera para reverificar |

La instalacion automatica de Java/JDK es portable: queda dentro de la
carpeta del proyecto (`runtime/`), no pide administrador y no modifica
el sistema. Si ya tienes Java instalado, se detecta y no pregunta nada.

Importante: el **.exe portable ya incluye Java y el driver SQLite**, por lo
que no pide instalarlos en la PC destino. Sin embargo, **EJECUTAR_EXE.bat**
si verifica que el `.exe` este acompanado de sus carpetas `app\` y `runtime\`
(si se copio solo el archivo `.exe` no funcionara) y que Windows tenga el
Visual C++ Runtime x64; si falta cualquiera de esos requisitos, ofrece
instalarlo/generarlo **automaticamente** o **manualmente**.

## Modulos (como el sistema del video)

| Modulo | Que hace |
|---|---|
| Inicio | Ventas de hoy/mes, creditos por cobrar, ultimas ventas, alerta de stock bajo |
| Punto de Venta | Buscar o escanear codigo de barras, carrito, cliente, boleta/factura/ticket, IGV 18%, descuento, precio mayorista, efectivo/tarjeta/Yape/Plin/transferencia, vuelto, venta a credito, ticket imprimible (F2 cobrar, F3 buscar) |
| Productos | CRUD, codigo de barras (automatico si se deja vacio), categorias, precio compra/venta/mayorista, stock y stock minimo |
| Clientes | DNI/RUC, telefono, direccion, limite de credito |
| Proveedores | RUC, contacto, telefono, direccion |
| Compras | Compra a proveedor: aumenta stock y actualiza costo, historial |
| Ventas | Historial por fechas, detalle, anulacion con PIN (devuelve stock), reimprimir ticket |
| Creditos | Saldos por cobrar y registro de abonos |
| Caja | Apertura, ingresos, egresos/gastos, cierre con arqueo y diferencia |
| Reportes | Ventas por dia, mas vendidos, ganancia del mes, valor de inventario, exportar a Excel (CSV) |
| Usuarios | Admin y Cajero (el cajero ve menos modulos) |
| Configuracion | Empresa, RUC, IGV, moneda, PIN, codigo de registro, copia de seguridad |

Datos del video: usuario `Admin/admin`, codigo de registro `1234`,
PIN de eliminacion `2024` (ambos cambiables en Configuracion).

Nota: boleta/factura se generan como comprobantes internos con folio
B001/F001 e IGV; este sistema no envia comprobantes electronicos a SUNAT.

## Estructura del codigo fuente

```
src/main/java/com/ventas/
  Main.java                 Arranque: driver + BD + login
  db/Database.java          Conexion SQLite, descarga del driver, tablas y datos iniciales
  db/Repo.java              TODAS las consultas SQL (ventas, caja, creditos, reportes...)
  model/Models.java         Product, Client, Sale, etc.
  util/Util.java            Formatos, formularios, ticket, exportar CSV
  ui/Theme.java             Colores y botones reutilizables
  ui/LoginFrame.java        Pantalla de acceso y registro
  ui/MainFrame.java         Menu lateral de modulos
  ui/DashboardPanel.java    Inicio
  ui/PosPanel.java          Punto de venta
  ui/ProductsPanel.java     Productos
  ui/ClientsPanel.java      Clientes
  ui/SuppliersPanel.java    Proveedores
  ui/PurchasesPanel.java    Compras
  ui/SalesPanel.java        Historial de ventas
  ui/CreditsPanel.java      Creditos y abonos
  ui/CashPanel.java         Caja
  ui/ReportsPanel.java      Reportes
  ui/UsersPanel.java        Usuarios
  ui/SettingsPanel.java     Configuracion y backup
```

## Como mejorarlo

- **Nuevo campo en un modulo:** agregalo en la tabla en `Database.java`,
  en el modelo `Models.java`, en la consulta de `Repo.java` y en el
  formulario del panel `ui/*Panel.java`.
- **Nueva consulta o reporte:** agregala en `Repo.java` siguiendo el patron
  de los metodos existentes (cada metodo abre y cierra su conexion).
- **Cambiar colores/diseno:** todo esta centralizado en `ui/Theme.java`.
- **Compilar tus cambios:** doble clic en `COMPILAR.bat`, o con Maven:
  `mvn package` (usa el `pom.xml` incluido, descarga el driver solo).
- **Abrir en IDE:** importa la carpeta como proyecto Maven en IntelliJ,
  Eclipse o NetBeans y ejecuta `com.ventas.Main`.

## Base de datos

SQLite en `data/ventas.db` (13 tablas: usuarios, config, categorias,
productos, clientes, proveedores, ventas, venta_detalle, compras,
compra_detalle, credito_abonos, caja_sesiones, caja_movimientos).
Puedes abrirla con DB Browser for SQLite. Copias de seguridad desde
Configuracion, quedan en `backups/`. Los tickets quedan en `tickets/`.

## Estructura del repositorio

```
.
├── src/main/java/com/ventas/   Codigo fuente (Java 17, Swing)
├── pom.xml                     Build Maven (descarga el driver SQLite)
├── MANIFEST.MF                 Manifiesto del JAR
├── INICIAR.bat                 Menu principal (Windows)
├── EJECUTAR.bat / .sh          Ejecutar el sistema (JAR)
├── EJECUTAR_EXE.bat            Ejecutar el .exe con verificacion de requisitos
├── COMPILAR.bat / compilar.sh  Compilar el codigo fuente
├── CREAR_EXE.bat               Generar el .exe con Java incluido
├── VERIFICAR_REQUISITOS.bat    Verificar/instalar requisitos
├── requisitos.ps1              Logica de verificacion e instalacion
├── .github/                    Workflow de CI, plantillas de issues y PRs
├── .gitignore                  Archivos generados excluidos
├── CONTRIBUTING.md             Guia para contribuir
├── SECURITY.md                 Consideraciones de seguridad
├── LICENSE                     Licencia MIT
└── README.md / LEEME.txt       Documentacion
```

Los archivos generados en tiempo de ejecucion o de empaquetado (`runtime/`,
`dist/`, `instalador/`, `lib/*.jar`, `target/`, `out/`, `data/`, `backups/`,
`tickets/`, `SistemaVentas.jar`, `sources.txt`, `CODIGO_FUENTE.txt`) **no se
versionan**; se generan automaticamente al compilar o ejecutar. El `.jar`
compilado se puede obtener con `COMPILAR.bat` o `mvn package`.

## Seguridad

Las credenciales y PIN incluidos (`Admin/admin`, `cajero/cajero123`, registro
`1234`, PIN `2024`) son valores de demostracion: cambialos en **Configuracion**
antes de usar el sistema con datos reales. Este software no envia comprobantes
electronicos a SUNAT. Consulta [SECURITY.md](SECURITY.md).

## Contribuir y licencia

Si quieres reportar un error, proponer mejoras o enviar cambios, revisa
[CONTRIBUTING.md](CONTRIBUTING.md). Este proyecto se distribuye bajo la
[licencia MIT](LICENSE).
