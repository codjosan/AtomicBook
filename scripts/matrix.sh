#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
JAVA=java
if [ -n "${JAVA_HOME:-}" ]; then JAVA="$JAVA_HOME/bin/java"; fi
events="${1:-5000000}"
mkdir -p reports
for traffic in steady burst; do
  for readers in 1 4 8; do
    log="reports/$traffic-$readers-$events.txt"
    if "$JAVA" -cp build/classes atomicbook.Main benchmark "--events=$events" "--traffic=$traffic" "--readers=$readers" --paced=true > "$log" 2>&1; then
      cat "$log"
    else
      cat "$log"
      exit 1
    fi
  done
done
