#!/usr/bin/env bash
# Diz onde está o Java 25.
[ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/javac" ] && "$JAVA_HOME/bin/javac" -version 2>&1 | grep -q "javac 25" && { echo "$JAVA_HOME/bin"; exit; }
for j in ~/.gradle/jdks/*25*/bin; do [ -x "$j/javac" ] && { echo "$j"; exit; }; done
echo "Falta o Java 25 (JDK)." >&2; exit 1
