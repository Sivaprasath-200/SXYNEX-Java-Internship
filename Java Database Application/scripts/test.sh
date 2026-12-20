#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MAIN_OUT="$ROOT_DIR/out/main"
TEST_OUT="$ROOT_DIR/out/test"
DRIVER_JAR="$ROOT_DIR/lib/postgresql-42.7.5.jar"

mkdir -p "$MAIN_OUT" "$TEST_OUT"

mapfile -t MAIN_SOURCES < <(find "$ROOT_DIR/src/main/java" -name "*.java")
javac -encoding UTF-8 -d "$MAIN_OUT" -cp "$DRIVER_JAR" "${MAIN_SOURCES[@]}"

mapfile -t TEST_SOURCES < <(find "$ROOT_DIR/src/test/java" -name "*.java")
javac -encoding UTF-8 -d "$TEST_OUT" -cp "$MAIN_OUT:$DRIVER_JAR" "${TEST_SOURCES[@]}"

java -cp "$TEST_OUT:$MAIN_OUT:$DRIVER_JAR" com.swynex.dbapp.ApplicationTestRunner "$@"
