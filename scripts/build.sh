#!/usr/bin/env bash
# Compila o NetworkCore. Requisitos: JDK 25 e Maven 3.9+.
set -euo pipefail
cd "$(dirname "$0")/.."

command -v mvn >/dev/null 2>&1 || { echo "Maven (mvn) não encontrado no PATH." >&2; exit 1; }
java -version
mvn -B -ntp clean package
echo "Jar gerado:"
ls -1 target/NetworkCore-*.jar
