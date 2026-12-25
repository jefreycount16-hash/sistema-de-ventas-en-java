# ============================================================
#  Sistema de Ventas - Verificador e instalador de requisitos
#  Si falta un requisito previo, pregunta:
#    [1] Instalar automaticamente
#    [2] Instalar manualmente (abre la pagina oficial)
#    [3] Cancelar / Omitir
#  Uso: requisitos.ps1 -Accion menu|ejecutar|compilar|exe|exe-ejecutar|verificar
# ============================================================
param(
    [string]$Accion = "menu",
    [switch]$SinPausa
)

$ErrorActionPreference = "Stop"
$script:Raiz = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $script:Raiz
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$script:UrlSqlite = "https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.46.1.3/sqlite-jdbc-3.46.1.3.jar"
$script:UrlSlf4j  = "https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.13/slf4j-api-2.0.13.jar"

function Escribir-Titulo([string]$Texto) {
    Write-Host ""
    Write-Host "============================================================" -ForegroundColor Cyan
    Write-Host " $Texto" -ForegroundColor Cyan
    Write-Host "============================================================" -ForegroundColor Cyan
}

# Pregunta al usuario como instalar el requisito que falta.
# Devuelve: auto | manual | cancelar
function Preguntar-Instalacion {
    param([string]$Nombre, [string]$Detalle, [bool]$Opcional = $false)
    while ($true) {
        Write-Host ""
        Write-Host "FALTA UN REQUISITO PREVIO: $Nombre" -ForegroundColor Yellow
        if ($Detalle) { Write-Host $Detalle }
        Write-Host ""
        Write-Host "  [1] Instalar AUTOMATICAMENTE (recomendado)"
        Write-Host "  [2] Instalar MANUALMENTE (se abre la pagina oficial)"
        if ($Opcional) { Write-Host "  [3] Omitir este requisito" }
        else           { Write-Host "  [3] Cancelar" }
        $opcion = Read-Host "Elija una opcion (1/2/3)"
        if ($opcion -eq "1") { return "auto" }
        if ($opcion -eq "2") { return "manual" }
        if ($opcion -eq "3") { return "cancelar" }
        Write-Host "Opcion no valida, escriba 1, 2 o 3." -ForegroundColor Red
    }
}

# Tras abrir la pagina oficial, espera a que el usuario instale a mano.
# Devuelve $true si quiere volver a verificar, $false si cancela.
function Esperar-InstalacionManual {
    param([string[]]$Instrucciones)
    Write-Host ""
    Write-Host "INSTALACION MANUAL:" -ForegroundColor Yellow
    foreach ($linea in $Instrucciones) { Write-Host "  $linea" }
    Write-Host ""
    $r = Read-Host "Cuando termine de instalar, presione ENTER para volver a verificar (o escriba C para cancelar)"
    return ($r -ne "C" -and $r -ne "c")
}

function Actualizar-Path {
    $maquina = [Environment]::GetEnvironmentVariable("Path", "Machine")
    $usuario = [Environment]::GetEnvironmentVariable("Path", "User")
    $env:Path = $maquina + ";" + $usuario
}

function Descargar([string]$Url, [string]$Destino) {
    Write-Host "Descargando $Url"
    $carpeta = Split-Path -Parent $Destino
    if ($carpeta -and -not (Test-Path $carpeta)) {
        New-Item -ItemType Directory -Force -Path $carpeta | Out-Null
    }
    Invoke-WebRequest -Uri $Url -OutFile $Destino -UseBasicParsing | Out-Null
}

# ---------------- Java / JDK ----------------
function Get-VersionMayorJava([string]$JavaExe) {
    $previo = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        $salida = & $JavaExe -version 2>&1 | Out-String
    } catch { $salida = "" }
    $ErrorActionPreference = $previo
    if ($salida -match 'version "(\d+)(?:\.(\d+))?') {
        $mayor = [int]$Matches[1]
        if ($mayor -eq 1) { return [int]$Matches[2] }  # Java 1.8 = 8
        return $mayor
    }
    return 0
}

function Test-HomeJava {
    param([string]$HomeJava, [bool]$NecesitaJdk, [bool]$NecesitaJpackage)
    if (-not $HomeJava) { return $false }
    $javaExe = Join-Path $HomeJava "bin\java.exe"
    if (-not (Test-Path $javaExe)) { return $false }
    if ((Get-VersionMayorJava $javaExe) -lt 17) { return $false }
    if ($NecesitaJdk) {
        if (-not (Test-Path (Join-Path $HomeJava "bin\javac.exe"))) { return $false }
        if (-not (Test-Path (Join-Path $HomeJava "bin\jar.exe")))   { return $false }
    }
    if ($NecesitaJpackage) {
        if (-not (Test-Path (Join-Path $HomeJava "bin\jpackage.exe"))) { return $false }
    }
    return $true
}

# Busca Java en: runtime\ (portable instalado por este script), JAVA_HOME,
# PATH y carpetas tipicas de instalacion. Devuelve la carpeta HOME o $null.
function Find-HomeJava {
    param([bool]$NecesitaJdk = $false, [bool]$NecesitaJpackage = $false)
    $candidatos = @()
    $runtime = Join-Path $script:Raiz "runtime"
    if (Test-Path $runtime) {
        Get-ChildItem -Path $runtime -Recurse -Filter "java.exe" -ErrorAction SilentlyContinue |
            Where-Object { $_.FullName -match "\\bin\\java\.exe$" } |
            ForEach-Object { $candidatos += (Split-Path -Parent (Split-Path -Parent $_.FullName)) }
    }
    if ($env:JAVA_HOME) { $candidatos += $env:JAVA_HOME }
    $cmd = Get-Command java -ErrorAction SilentlyContinue
    if ($cmd) { $candidatos += (Split-Path -Parent (Split-Path -Parent $cmd.Source)) }
    $patrones = @(
        "$env:ProgramFiles\Eclipse Adoptium\jdk-17*",
        "$env:ProgramFiles\Eclipse Adoptium\jre-17*",
        "$env:ProgramFiles\Java\jdk-17*",
        "$env:ProgramFiles\Java\jre-17*",
        "$env:ProgramFiles\Microsoft\jdk-17*"
    )
    foreach ($patron in $patrones) {
        Get-ChildItem -Path $patron -Directory -ErrorAction SilentlyContinue |
            ForEach-Object { $candidatos += $_.FullName }
    }
    foreach ($homeJava in ($candidatos | Select-Object -Unique)) {
        if (Test-HomeJava $homeJava $NecesitaJdk $NecesitaJpackage) { return $homeJava }
    }
    return $null
}

# Instalacion automatica: descarga Temurin 17 portable dentro de runtime\
# (no necesita administrador ni modifica el sistema).
function Install-JavaAutomatico([bool]$NecesitaJdk) {
    $tipo = "jre"
    if ($NecesitaJdk) { $tipo = "jdk" }
    $url = "https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/$tipo/hotspot/normal/eclipse?project=jdk"
    $runtime = Join-Path $script:Raiz "runtime"
    $destino = Join-Path $runtime ($tipo + "17")
    $zip = Join-Path $runtime "descarga-$tipo.zip"
    if (Test-Path $destino) { Remove-Item $destino -Recurse -Force }
    Descargar $url $zip
    Write-Host "Descomprimiendo en la carpeta runtime ..."
    Expand-Archive -Path $zip -DestinationPath $destino -Force
    Remove-Item $zip -Force -ErrorAction SilentlyContinue
    Write-Host "Instalacion automatica terminada." -ForegroundColor Green
}

function Asegurar-Java {
    param([bool]$NecesitaJdk = $false, [bool]$NecesitaJpackage = $false)
    while ($true) {
        $homeJava = Find-HomeJava $NecesitaJdk $NecesitaJpackage
        if ($homeJava) {
            Write-Host "[OK] Java 17+ encontrado en: $homeJava" -ForegroundColor Green
            return $homeJava
        }
        $nombre = "Java 17 o superior"
        $detalle = "Se necesita para ejecutar el sistema. La instalacion automatica descarga Temurin 17 portable en la carpeta runtime\ (sin administrador, aprox. 50 MB)."
        if ($NecesitaJdk) {
            $nombre = "JDK 17 o superior (javac, jar y jpackage)"
            $detalle = "Se necesita para compilar y crear el .exe. La instalacion automatica descarga Temurin JDK 17 portable en la carpeta runtime\ (sin administrador, aprox. 190 MB)."
        }
        $opcion = Preguntar-Instalacion $nombre $detalle
        if ($opcion -eq "auto") {
            try { Install-JavaAutomatico $NecesitaJdk }
            catch {
                Write-Host "La instalacion automatica fallo: $($_.Exception.Message)" -ForegroundColor Red
                Write-Host "Verifique su conexion a internet e intentelo de nuevo, o elija instalacion manual."
            }
        }
        elseif ($opcion -eq "manual") {
            Start-Process "https://adoptium.net/temurin/releases/?version=17"
            $seguir = Esperar-InstalacionManual @(
                "1. En la pagina que se abrio, elija: Version 17, Windows, x64, JDK.",
                "2. Descargue el instalador .msi y ejecutelo.",
                "3. Durante la instalacion active las opciones de agregar al PATH y JAVA_HOME si aparecen.",
                "4. Al terminar, vuelva a esta ventana."
            )
            if (-not $seguir) { throw "Cancelado por el usuario." }
            Actualizar-Path
            if (-not (Find-HomeJava $NecesitaJdk $NecesitaJpackage)) {
                Write-Host "Todavia no se detecta Java 17+. Si ya lo instalo, cierre y vuelva a abrir este archivo." -ForegroundColor Yellow
            }
        }
        else { throw "Cancelado por el usuario." }
    }
}

# ---------------- Driver SQLite ----------------
function Test-Driver {
    $a = Join-Path $script:Raiz "lib\sqlite-jdbc.jar"
    $b = Join-Path $script:Raiz "lib\slf4j-api.jar"
    if (-not (Test-Path $a) -or -not (Test-Path $b)) { return $false }
    if ((Get-Item $a).Length -lt 100000) { return $false }
    if ((Get-Item $b).Length -lt 10000)  { return $false }
    return $true
}

function Asegurar-Driver {
    while ($true) {
        if (Test-Driver) {
            Write-Host "[OK] Driver SQLite encontrado en lib\" -ForegroundColor Green
            return
        }
        $opcion = Preguntar-Instalacion "Driver SQLite (lib\sqlite-jdbc.jar)" `
            "Es la libreria que conecta Java con la base de datos SQLite. La instalacion automatica la descarga de Maven Central."
        if ($opcion -eq "auto") {
            try {
                Descargar $script:UrlSqlite (Join-Path $script:Raiz "lib\sqlite-jdbc.jar")
                Descargar $script:UrlSlf4j  (Join-Path $script:Raiz "lib\slf4j-api.jar")
                Write-Host "Driver instalado automaticamente." -ForegroundColor Green
            } catch {
                Write-Host "La descarga automatica fallo: $($_.Exception.Message)" -ForegroundColor Red
                Write-Host "Verifique su conexion a internet e intentelo de nuevo, o elija instalacion manual."
            }
        }
        elseif ($opcion -eq "manual") {
            $lib = Join-Path $script:Raiz "lib"
            if (-not (Test-Path $lib)) { New-Item -ItemType Directory -Force -Path $lib | Out-Null }
            Start-Process "https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.46.1.3/"
            Start-Process explorer.exe $lib
            $seguir = Esperar-InstalacionManual @(
                "1. Descargue sqlite-jdbc-3.46.1.3.jar desde la pagina que se abrio.",
                "2. Descargue tambien slf4j-api-2.0.13.jar desde:",
                "   https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.13/",
                "3. Copie ambos a la carpeta lib\ que se abrio y renombrelos exactamente a:",
                "   sqlite-jdbc.jar   y   slf4j-api.jar",
                "4. Al terminar, vuelva a esta ventana."
            )
            if (-not $seguir) { throw "Cancelado por el usuario." }
            if (-not (Test-Driver)) {
                Write-Host "Todavia no se detectan los archivos en lib\ con el nombre correcto." -ForegroundColor Yellow
            }
        }
        else { throw "Cancelado por el usuario." }
    }
}

# ---------------- WiX (solo para el instalador .exe) ----------------
function Find-WiX {
    $cmd = Get-Command candle -ErrorAction SilentlyContinue
    if ($cmd) { return (Split-Path -Parent $cmd.Source) }
    $patrones = @(
        "${env:ProgramFiles(x86)}\WiX Toolset v3*\bin",
        "$env:ProgramFiles\WiX Toolset v3*\bin"
    )
    foreach ($patron in $patrones) {
        $dir = Get-ChildItem -Path $patron -Directory -ErrorAction SilentlyContinue |
               Select-Object -First 1
        if ($dir -and (Test-Path (Join-Path $dir.FullName "candle.exe"))) {
            return $dir.FullName
        }
    }
    return $null
}

# Devuelve $true si WiX quedo disponible, $false si el usuario lo omite.
function Asegurar-WiX {
    while ($true) {
        $wix = Find-WiX
        if ($wix) {
            Write-Host "[OK] WiX Toolset encontrado en: $wix" -ForegroundColor Green
            if ($env:Path -notlike "*$wix*") { $env:Path = $wix + ";" + $env:Path }
            return $true
        }
        $opcion = Preguntar-Instalacion "WiX Toolset 3 (solo para crear el INSTALADOR .exe)" `
            "El .exe portable ya se puede crear sin WiX. WiX solo se necesita para el instalador con accesos directos. La instalacion automatica usa winget y puede pedir permiso de administrador." $true
        if ($opcion -eq "auto") {
            $winget = Get-Command winget -ErrorAction SilentlyContinue
            if (-not $winget) {
                Write-Host "winget no esta disponible en esta PC. Elija instalacion manual u omitir." -ForegroundColor Red
                continue
            }
            try {
                & winget install -e --id WiXToolset.WiXToolset --accept-package-agreements --accept-source-agreements | Out-Host
                Actualizar-Path
                if (-not (Find-WiX)) {
                    Write-Host "WiX se instalo pero aun no se detecta. Puede omitirlo y crear solo el .exe portable." -ForegroundColor Yellow
                }
            } catch {
                Write-Host "La instalacion automatica de WiX fallo: $($_.Exception.Message)" -ForegroundColor Red
            }
        }
        elseif ($opcion -eq "manual") {
            Start-Process "https://wixtoolset.org/"
            $seguir = Esperar-InstalacionManual @(
                "1. Descargue WiX Toolset v3 desde la pagina que se abrio.",
                "2. Instalelo con el asistente (puede pedir permiso de administrador).",
                "3. Al terminar, vuelva a esta ventana."
            )
            if (-not $seguir) { return $false }
            Actualizar-Path
        }
        else {
            Write-Host "Se omite WiX: se creara solo el .exe portable." -ForegroundColor Yellow
            return $false
        }
    }
}

# ---------------- Requisitos para EJECUTAR el .exe ----------------
# El .exe portable lleva Java y el driver incluidos. En Windows puede
# necesitar el Visual C++ Redistributable x64 para el lanzador nativo.
function Test-VcRedistX64 {
    $claves = @(
        "HKLM:\SOFTWARE\Microsoft\VisualStudio\14.0\VC\Runtimes\x64",
        "HKLM:\SOFTWARE\WOW6432Node\Microsoft\VisualStudio\14.0\VC\Runtimes\x64"
    )
    foreach ($clave in $claves) {
        if (Test-Path $clave) {
            try {
                if ((Get-ItemProperty -Path $clave -ErrorAction Stop).Installed -eq 1) { return $true }
            } catch { }
        }
    }
    $sys = Join-Path $env:WINDIR "System32"
    if ((Test-Path (Join-Path $sys "vcruntime140.dll")) -and
        (Test-Path (Join-Path $sys "msvcp140.dll"))) { return $true }
    return $false
}

function Asegurar-VcRedist {
    $url = "https://aka.ms/vs/17/release/vc_redist.x64.exe"
    while (-not (Test-VcRedistX64)) {
        $opcion = Preguntar-Instalacion "Microsoft Visual C++ Redistributable 2015-2022 (x64)" `
            "El lanzador del .exe puede necesitarlo en Windows. La instalacion automatica descarga e instala vc_redist.x64.exe (puede pedir permiso de administrador)."
        if ($opcion -eq "auto") {
            try {
                $destino = Join-Path $env:TEMP "vc_redist.x64.exe"
                Descargar $url $destino
                $proceso = Start-Process -FilePath $destino -ArgumentList "/install", "/quiet", "/norestart" -Wait -PassThru
                if ($proceso.ExitCode -ne 0 -and $proceso.ExitCode -ne 3010) {
                    Write-Host "El instalador devolvio el codigo $($proceso.ExitCode). Pruebe la instalacion manual." -ForegroundColor Yellow
                } else {
                    Write-Host "Visual C++ Runtime instalado automaticamente." -ForegroundColor Green
                }
            } catch {
                Write-Host "La instalacion automatica fallo: $($_.Exception.Message)" -ForegroundColor Red
                Write-Host "Verifique su conexion e intentelo de nuevo, o elija instalacion manual."
            }
        }
        elseif ($opcion -eq "manual") {
            Start-Process $url
            $seguir = Esperar-InstalacionManual @(
                "1. En la pagina que se abrio, descargue vc_redist.x64.exe.",
                "2. Ejecutelo y acepte los terminos (puede pedir permiso de administrador).",
                "3. Al terminar, vuelva a esta ventana."
            )
            if (-not $seguir) { throw "Cancelado por el usuario." }
        }
        else { throw "Cancelado por el usuario." }
    }
    Write-Host "[OK] Visual C++ Runtime x64 encontrado" -ForegroundColor Green
}

# Busca el .exe en dist\ (portable) o en la carpeta de instalacion estandar.
function Find-ExeSistema {
    $programFilesX86 = ${env:ProgramFiles(x86)}
    $rutas = @(
        (Join-Path $script:Raiz "dist\SistemaVentas\SistemaVentas.exe"),
        (Join-Path $env:ProgramFiles "SistemaVentas\SistemaVentas.exe"),
        (Join-Path $env:LOCALAPPDATA "Programs\SistemaVentas\SistemaVentas.exe")
    )
    if ($programFilesX86) { $rutas += (Join-Path $programFilesX86 "SistemaVentas\SistemaVentas.exe") }
    foreach ($r in $rutas) {
        if ($r -and (Test-Path $r)) { return $r }
    }
    return $null
}

# Verifica que el .exe tenga junto a si las carpetas app\ y runtime\ con Java.
function Test-ExeCompleto([string]$ExePath) {
    $dir = Split-Path -Parent $ExePath
    if (-not (Test-Path (Join-Path $dir "app\SistemaVentas.cfg"))) { return $false }
    if (-not (Test-Path (Join-Path $dir "app\SistemaVentas.jar"))) { return $false }
    if (-not (Test-Path (Join-Path $dir "runtime\bin\java.exe"))) { return $false }
    return $true
}

# ---------------- Acciones ----------------
function Compilar-Sistema([string]$HomeJdk) {
    $javac = Join-Path $HomeJdk "bin\javac.exe"
    $jar   = Join-Path $HomeJdk "bin\jar.exe"
    $out = Join-Path $script:Raiz "out"
    if (Test-Path $out) { Remove-Item $out -Recurse -Force }
    New-Item -ItemType Directory -Force -Path $out | Out-Null
    $fuentes = Get-ChildItem -Path (Join-Path $script:Raiz "src\main\java") -Recurse -Filter "*.java" |
               ForEach-Object { '"' + $_.FullName.Replace("\", "/") + '"' }
    Set-Content -Path (Join-Path $script:Raiz "sources.txt") -Value $fuentes -Encoding ASCII
    Write-Host "Compilando codigo fuente..."
    & $javac -encoding UTF-8 -cp "lib\*" -d out "@sources.txt"
    if ($LASTEXITCODE -ne 0) { throw "Error de compilacion." }
    & $jar cfm SistemaVentas.jar MANIFEST.MF -C out .
    if ($LASTEXITCODE -ne 0) { throw "No se pudo crear SistemaVentas.jar." }
    Write-Host "[OK] SistemaVentas.jar creado." -ForegroundColor Green
}

function Accion-Ejecutar {
    Escribir-Titulo "SISTEMA DE VENTAS - Verificando requisitos"
    $homeJava = Asegurar-Java $false $false
    Asegurar-Driver
    $jarSistema = Join-Path $script:Raiz "SistemaVentas.jar"
    while (-not (Test-Path $jarSistema)) {
        $opcion = Preguntar-Instalacion "SistemaVentas.jar (el programa compilado)" `
            "No se encontro el programa compilado. La opcion automatica lo compila ahora desde el codigo fuente."
        if ($opcion -eq "auto") {
            $homeJdk = Asegurar-Java $true $false
            Compilar-Sistema $homeJdk
        }
        elseif ($opcion -eq "manual") {
            $seguir = Esperar-InstalacionManual @(
                "1. Cierre esta ventana.",
                "2. Haga doble clic en COMPILAR.bat y espere a que termine.",
                "3. Luego vuelva a abrir EJECUTAR.bat."
            )
            if (-not $seguir) { throw "Cancelado por el usuario." }
        }
        else { throw "Cancelado por el usuario." }
    }
    $javaw = Join-Path $homeJava "bin\javaw.exe"
    if (-not (Test-Path $javaw)) { $javaw = Join-Path $homeJava "bin\java.exe" }
    Write-Host "Iniciando el sistema..." -ForegroundColor Green
    Start-Process -FilePath $javaw -ArgumentList "-jar", "SistemaVentas.jar" -WorkingDirectory $script:Raiz
    $script:Lanzado = $true
}

function Accion-Compilar {
    Escribir-Titulo "COMPILAR - Verificando requisitos"
    $homeJdk = Asegurar-Java $true $false
    Asegurar-Driver
    Compilar-Sistema $homeJdk
    Write-Host "Abra EJECUTAR.bat para iniciar el sistema."
}

# Crea solo el .exe portable (dist\SistemaVentas\SistemaVentas.exe) y devuelve su ruta.
function Crear-ExePortable([string]$HomeJdk) {
    $appInput = Join-Path $script:Raiz "app-input"
    $dist = Join-Path $script:Raiz "dist"
    if (Test-Path $appInput) { Remove-Item $appInput -Recurse -Force }
    if (Test-Path $dist) { Remove-Item $dist -Recurse -Force }
    New-Item -ItemType Directory -Force -Path (Join-Path $appInput "lib") | Out-Null
    Copy-Item (Join-Path $script:Raiz "SistemaVentas.jar") $appInput
    Copy-Item (Join-Path $script:Raiz "lib\sqlite-jdbc.jar") (Join-Path $appInput "lib")
    Copy-Item (Join-Path $script:Raiz "lib\slf4j-api.jar")  (Join-Path $appInput "lib")

    $jpackage = Join-Path $HomeJdk "bin\jpackage.exe"
    Write-Host "Creando .exe portable con Java incluido..."
    & $jpackage --type app-image --name SistemaVentas --input app-input `
        --main-jar SistemaVentas.jar --main-class com.ventas.Main `
        --dest dist --java-options "-Dfile.encoding=UTF-8"
    if ($LASTEXITCODE -ne 0) { throw "No se pudo crear el .exe portable." }

    $leemeExe = @"
SISTEMA DE VENTAS (.exe portable)
================================
Abra SistemaVentas.exe para iniciar. Usuario: Admin / admin

Este .exe ya incluye Java y el driver SQLite: la PC donde se copie
NO necesita instalar Java ni el driver. Si el lanzador pidiera el
Visual C++ Runtime x64, EJECUTAR_EXE.bat lo detecta y ofrece
instalarlo automatica o manualmente.

IMPORTANTE: copie la carpeta SistemaVentas COMPLETA (con las carpetas
app y runtime). Si copia solo el archivo .exe, no funcionara.
La base de datos se crea sola en app\data\ventas.db
"@
    Set-Content -Path (Join-Path $dist "SistemaVentas\LEEME_EXE.txt") -Value $leemeExe -Encoding UTF8
    Write-Host ""
    Write-Host "[OK] EXE portable creado: dist\SistemaVentas\SistemaVentas.exe" -ForegroundColor Green
    Write-Host "Copie la carpeta dist\SistemaVentas completa a cualquier PC con Windows."
    return (Join-Path $dist "SistemaVentas\SistemaVentas.exe")
}

function Accion-CrearExe {
    Escribir-Titulo "CREAR EXE - Verificando requisitos"
    $homeJdk = Asegurar-Java $true $true
    Asegurar-Driver
    Compilar-Sistema $homeJdk
    Crear-ExePortable $homeJdk | Out-Null

    if (Asegurar-WiX) {
        $instalador = Join-Path $script:Raiz "instalador"
        if (Test-Path $instalador) { Remove-Item $instalador -Recurse -Force }
        Write-Host "Creando instalador .exe..."
        & (Join-Path $homeJdk "bin\jpackage.exe") --type exe --name SistemaVentas --input app-input `
            --main-jar SistemaVentas.jar --main-class com.ventas.Main `
            --dest instalador --win-shortcut --win-menu `
            --java-options "-Dfile.encoding=UTF-8"
        if ($LASTEXITCODE -eq 0) {
            Write-Host "[OK] Instalador creado en la carpeta instalador\" -ForegroundColor Green
        } else {
            Write-Host "El instalador no se pudo crear, pero el .exe portable de dist\ ya funciona." -ForegroundColor Yellow
        }
    }
}

# Verifica los requisitos para abrir el .exe y lo lanza.
# Si falta el .exe, su estructura completa o el Visual C++ Runtime,
# pregunta si instalar/generar AUTOMATICAMENTE o MANUALMENTE.
function Accion-EjecutarExe {
    Escribir-Titulo "EJECUTAR EXE - Verificando requisitos"
    if ($env:OS -and $env:OS -notlike "*Windows*") {
        throw "El archivo .exe solo se puede ejecutar en Windows. En Linux/Mac use EJECUTAR.sh"
    }

    $exe = $null
    while ($true) {
        $exe = Find-ExeSistema
        if ($exe -and (Test-ExeCompleto $exe)) {
            Write-Host "[OK] Ejecutable completo encontrado: $exe" -ForegroundColor Green
            break
        }
        if ($exe) {
            $nombre = "Instalacion completa del .exe (carpetas app\ y runtime\)"
            $detalle = "Se encontro $exe pero esta incompleto: copie la carpeta SistemaVentas completa (con app\ y runtime\), no solo el archivo .exe. La opcion automatica lo regenera desde el codigo fuente."
        } else {
            $nombre = "SistemaVentas.exe (ejecutable portable)"
            $detalle = "Todavia no se creo el .exe. La opcion automatica verifica JDK 17 y el driver SQLite, y genera dist\SistemaVentas\SistemaVentas.exe con Java incluido."
        }
        $opcion = Preguntar-Instalacion $nombre $detalle
        if ($opcion -eq "auto") {
            $homeJdk = Asegurar-Java $true $true
            Asegurar-Driver
            Crear-ExePortable $homeJdk | Out-Null
        }
        elseif ($opcion -eq "manual") {
            $seguir = Esperar-InstalacionManual @(
                "1. Haga doble clic en CREAR_EXE.bat y espere a que termine, o copie la carpeta dist\SistemaVentas completa.",
                "2. Si lo copia desde otra PC, incluya obligatoriamente las carpetas app\ y runtime\.",
                "3. Al terminar, vuelva a esta ventana."
            )
            if (-not $seguir) { throw "Cancelado por el usuario." }
        }
        else { throw "Cancelado por el usuario." }
    }

    Asegurar-VcRedist

    Write-Host "Iniciando SistemaVentas.exe..." -ForegroundColor Green
    Start-Process -FilePath $exe -WorkingDirectory (Split-Path -Parent $exe)
    $script:Lanzado = $true
}

function Accion-Verificar {
    Escribir-Titulo "VERIFICACION DE REQUISITOS"
    $java = Find-HomeJava $false $false
    $jdk  = Find-HomeJava $true $true
    Write-Host ("Java 17+ para ejecutar : " + $(if ($java) { "OK  ($java)" } else { "FALTA" }))
    Write-Host ("JDK 17+ para crear EXE : " + $(if ($jdk)  { "OK  ($jdk)" }  else { "FALTA" }))
    Write-Host ("Driver SQLite en lib\  : " + $(if (Test-Driver) { "OK" } else { "FALTA" }))
    $wix = Find-WiX
    Write-Host ("WiX (solo instalador)  : " + $(if ($wix) { "OK  ($wix)" } else { "FALTA (opcional)" }))
    Write-Host ("SistemaVentas.jar      : " + $(if (Test-Path (Join-Path $script:Raiz "SistemaVentas.jar")) { "OK" } else { "FALTA (se compila)" }))
    $exeVerificar = Find-ExeSistema
    Write-Host ("SistemaVentas.exe      : " + $(if ($exeVerificar -and (Test-ExeCompleto $exeVerificar)) { "OK  ($exeVerificar)" } else { "FALTA (opcional, se crea con CREAR_EXE.bat)" }))
    Write-Host ("Visual C++ Runtime x64 : " + $(if (Test-VcRedistX64) { "OK" } else { "FALTA (para ejecutar el .exe)" }))
    Write-Host ""
    Write-Host "Instalando lo que falte (se le preguntara automatico o manual)..."
    Asegurar-Java $true $true | Out-Null
    Asegurar-Driver
    Asegurar-WiX | Out-Null
    Asegurar-VcRedist
    Write-Host ""
    Write-Host "Requisitos completos. Ya puede ejecutar el sistema, el .exe o crear el .exe." -ForegroundColor Green
}

function Accion-Menu {
    while ($true) {
        Escribir-Titulo "SISTEMA DE VENTAS JAVA + SQLITE"
        Write-Host "  [1] Ejecutar el sistema (JAR)"
        Write-Host "  [2] Crear el .exe (portable + instalador)"
        Write-Host "  [3] Ejecutar el .exe generado"
        Write-Host "  [4] Compilar desde el codigo fuente"
        Write-Host "  [5] Verificar / instalar requisitos previos"
        Write-Host "  [6] Salir"
        $opcion = Read-Host "Elija una opcion (1-6)"
        try {
            if ($opcion -eq "1") { Accion-Ejecutar; return }
            elseif ($opcion -eq "2") { Accion-CrearExe }
            elseif ($opcion -eq "3") { Accion-EjecutarExe; return }
            elseif ($opcion -eq "4") { Accion-Compilar }
            elseif ($opcion -eq "5") { Accion-Verificar }
            elseif ($opcion -eq "6") { return }
            else { Write-Host "Opcion no valida." -ForegroundColor Red }
        } catch {
            Write-Host ""
            Write-Host $_.Exception.Message -ForegroundColor Yellow
        }
    }
}

# ---------------- Programa principal ----------------
$codigoSalida = 0
try {
    switch ($Accion.ToLower()) {
        "ejecutar"     { Accion-Ejecutar }
        "compilar"     { Accion-Compilar }
        "exe"          { Accion-CrearExe }
        "exe-ejecutar" { Accion-EjecutarExe }
        "verificar"    { Accion-Verificar }
        default     { Accion-Menu }
    }
} catch {
    Write-Host ""
    Write-Host $_.Exception.Message -ForegroundColor Yellow
    $codigoSalida = 1
}
if (-not $SinPausa -and -not $script:Lanzado) {
    Write-Host ""
    Read-Host "Presione ENTER para cerrar" | Out-Null
}
exit $codigoSalida
