#!/bin/bash
# Si falta un requisito, pregunta: [1] automatico  [2] manual  [3] cancelar
cd "$(dirname "$0")"

preguntar() {
  echo ""
  echo "FALTA UN REQUISITO PREVIO: $1"
  echo "  [1] Instalar AUTOMATICAMENTE (recomendado)"
  echo "  [2] Instalar MANUALMENTE"
  echo "  [3] Cancelar"
  read -p "Elija una opcion (1/2/3): " OPCION
}

while ! command -v java >/dev/null 2>&1; do
  preguntar "Java 17 o superior"
  case "$OPCION" in
    1) if command -v apt-get >/dev/null; then sudo apt-get update && sudo apt-get install -y openjdk-17-jre;
       elif command -v dnf >/dev/null; then sudo dnf install -y java-17-openjdk;
       elif command -v brew >/dev/null; then brew install --cask temurin@17;
       else echo "No se detecto gestor de paquetes. Elija instalacion manual."; fi ;;
    2) echo "Descargue Temurin 17 desde https://adoptium.net/temurin/releases/?version=17"
       read -p "Cuando termine, presione ENTER para volver a verificar (C para cancelar): " R
       [ "$R" = "C" ] || [ "$R" = "c" ] && exit 1 ;;
    *) echo "Cancelado."; exit 1 ;;
  esac
done

mkdir -p lib
while [ ! -f lib/sqlite-jdbc.jar ] || [ ! -f lib/slf4j-api.jar ]; do
  preguntar "Driver SQLite (lib/sqlite-jdbc.jar)"
  case "$OPCION" in
    1) curl -L -o lib/sqlite-jdbc.jar "https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.46.1.3/sqlite-jdbc-3.46.1.3.jar"
       curl -L -o lib/slf4j-api.jar "https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.13/slf4j-api-2.0.13.jar" ;;
    2) echo "Descargue los .jar de https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.46.1.3/"
       echo "y copielos en lib/ como sqlite-jdbc.jar y slf4j-api.jar"
       read -p "Cuando termine, presione ENTER para volver a verificar (C para cancelar): " R
       [ "$R" = "C" ] || [ "$R" = "c" ] && exit 1 ;;
    *) echo "Cancelado."; exit 1 ;;
  esac
done

java -jar SistemaVentas.jar
