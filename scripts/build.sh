#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/classes
find src/main/java src/test/java -name '*.java' | sort > build/sources.txt
JAVAC=javac
if [ -n "${JAVA_HOME:-}" ]; then JAVAC="$JAVA_HOME/bin/javac"; fi
"$JAVAC" --release 17 -encoding UTF-8 -d build/classes @build/sources.txt
