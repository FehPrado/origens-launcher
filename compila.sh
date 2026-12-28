#!/usr/bin/env bash
# Compila o Origens Launcher em saida/origens-launcher.jar. Precisa do Java 25 (JAVA_HOME, ou o que o Gradle já baixou).
cd "$(dirname "$0")" || exit 1; J=$(./java.sh) || exit 1
mkdir -p saida/classes; "$J/javac" -encoding UTF-8 -Xlint:all,-serial -d saida/classes src/com/fehprado/launcher/*.java || exit 1
"$J/jar" --create --file saida/origens-launcher.jar --main-class com.fehprado.launcher.Origens -C saida/classes . -C recursos . && echo "saida/origens-launcher.jar"
