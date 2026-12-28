#!/usr/bin/env bash
# Testa o launcher sem internet e sem tocar no Minecraft de verdade. As fotos das telas ficam em saida/fotos.
cd "$(dirname "$0")" || exit 1; ./compila.sh || exit 1
J=$(./java.sh); D=:; case "$(uname -s)" in MINGW*|MSYS*) D=';';; esac; mkdir -p saida/teste saida/provisorio
"$J/javac" -encoding UTF-8 -cp saida/origens-launcher.jar -d saida/teste teste/com/fehprado/launcher/*.java || exit 1
"$J/jar" --create --file saida/falso.jar --main-class com.fehprado.launcher.Falso -C saida/teste com/fehprado/launcher/Falso.class
cd saida && "$J/java" -Dstdout.encoding=UTF-8 -Djava.awt.headless=true -cp "origens-launcher.jar${D}teste" com.fehprado.launcher.Teste falso.jar provisorio
