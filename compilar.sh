#!/bin/bash
set -e
cd "$(dirname "$0")"
mkdir -p lib out
[ -f lib/sqlite-jdbc.jar ] || curl -L -o lib/sqlite-jdbc.jar "https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.46.1.3/sqlite-jdbc-3.46.1.3.jar"
[ -f lib/slf4j-api.jar ] || curl -L -o lib/slf4j-api.jar "https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.13/slf4j-api-2.0.13.jar"
find src/main/java -name "*.java" > sources.txt
javac -encoding UTF-8 -cp "lib/*" -d out @sources.txt
jar cfm SistemaVentas.jar MANIFEST.MF -C out .
echo "LISTO: SistemaVentas.jar"
