#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
JAVA=java
if [ -n "${JAVA_HOME:-}" ]; then JAVA="$JAVA_HOME/bin/java"; fi
"$JAVA" -cp build/classes atomicbook.TestMain "${1:-baseline}"
