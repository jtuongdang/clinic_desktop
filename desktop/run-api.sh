#!/usr/bin/env bash
set -euo pipefail

DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$DIR"

JAR="$DIR/clinic-api/target/clinic-api-1.0.0-SNAPSHOT.jar"
if [ ! -f "$JAR" ] || [ "${1:-}" = "--build" ]; then
  echo "Building clinic-api..."
  mvn -pl clinic-api -am -DskipTests package
fi

exec java -jar "$JAR"
