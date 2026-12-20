#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT_DIR="$ROOT_DIR/out/main"
DRIVER_JAR="$ROOT_DIR/lib/postgresql-42.7.5.jar"

if [ ! -f "$DRIVER_JAR" ]; then
  echo "PostgreSQL JDBC driver not found at $DRIVER_JAR" >&2
  exit 1
fi

mkdir -p "$OUT_DIR"

mapfile -t SOURCES < <(find "$ROOT_DIR/src/main/java" -name "*.java")
javac -encoding UTF-8 -d "$OUT_DIR" -cp "$DRIVER_JAR" "${SOURCES[@]}"

java -cp "$OUT_DIR:$DRIVER_JAR" com.swynex.dbapp.Main "$@"
