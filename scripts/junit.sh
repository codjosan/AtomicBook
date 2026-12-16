#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
jar=lib/junit-platform-console-standalone.jar
[ -f "$jar" ] || { echo "Provide a local JUnit 5 standalone jar in lib/; no downloads."; exit 1; }
JAVAC=javac
JAVA=java
if [ -n "${JAVA_HOME:-}" ]; then JAVAC="$JAVA_HOME/bin/javac"; JAVA="$JAVA_HOME/bin/java"; fi
"$JAVAC" --release 17 -cp "build/classes:$jar" -d build/classes src/junit/java/atomicbook/JUnitAdapter.java
"$JAVA" -jar "$jar" execute --class-path build/classes --select-class atomicbook.JUnitAdapter
