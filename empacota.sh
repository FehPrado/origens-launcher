#!/usr/bin/env bash
# Faz os programas com o Java dentro. No Windows: instalador .exe e .zip. No Linux: .deb e .tar.gz. Ficam em saida/pronto.
set -e; cd "$(dirname "$0")"; ./compila.sh; J=$(./java.sh); V=$(sed -n 's/.*VERSAO="\([0-9.]*\)".*/\1/p' src/com/fehprado/launcher/Motor.java)
E=saida/entrada-$$; P=saida/programa; mkdir -p "$E" saida/pronto; cp saida/origens-launcher.jar "$E/"
if [ -e "$P" ]; then mv "$P" "saida/programa-antes-$$"; fi
# O instalador do NeoForge roda com este mesmo Java: por isso o java.se inteiro, e o java.exe não é retirado.
comum=(--app-version "$V" --vendor FehPrado --description "Instala e atualiza o mod Origens" --copyright "FehPrado. Mod não oficial.")
imagem=(--type app-image --name "Origens Launcher" --input "$E" --main-jar origens-launcher.jar --dest "$P" --add-modules java.se,jdk.unsupported,jdk.zipfs,jdk.management,jdk.crypto.ec,jdk.localedata,jdk.charsets --jlink-options "--strip-debug --no-man-pages --no-header-files --include-locales=en,pt" --java-options "-Xmx512m")
case "$(uname -s)" in
  MINGW*|MSYS*)
    "$J/jpackage" "${imagem[@]}" "${comum[@]}" --icon icone.ico
    "$J/jpackage" --type exe --app-image "$P/Origens Launcher" --name "Origens Launcher" "${comum[@]}" --dest saida/pronto --win-per-user-install --win-menu --win-shortcut --win-upgrade-uuid 6b0f8a3e-5d2c-4c55-9a53-0f1f2f7b7c11
    mv "saida/pronto/Origens Launcher-$V.exe" saida/pronto/OrigensLauncher-Windows-instalador.exe
    (cd "$P" && powershell -NoProfile -Command "Compress-Archive -Path 'Origens Launcher' -DestinationPath ../pronto/OrigensLauncher-Windows.zip -Force");;
  *)
    "$J/jpackage" "${imagem[@]}" "${comum[@]}" --icon icone.png
    "$J/jpackage" --type deb --app-image "$P/Origens Launcher" --name origens-launcher "${comum[@]}" --dest saida/pronto --linux-shortcut --linux-menu-group Game --linux-app-category games --linux-deb-maintainer FehPrado@users.noreply.github.com
    # O jpackage põe o atalho com o xdg-desktop-menu, que derruba a instalação onde não há área de trabalho completa. Vai direto no lugar padrão.
    D=saida/deb-$$; dpkg-deb -R saida/pronto/origens-launcher_*.deb "$D"; mkdir -p "$D/usr/share/applications"
    mv "$D"/opt/origens-launcher/lib/*.desktop "$D/usr/share/applications/origens-launcher.desktop"
    sed -i 's/^Name=.*/Name=Origens Launcher/; s/^Categories=.*/Categories=Game;/; /^MimeType=/d' "$D/usr/share/applications/origens-launcher.desktop"
    mv "$D/DEBIAN/postinst" "$D/DEBIAN/prerm" "$E/"; sed -i 's/, xdg-utils//' "$D/DEBIAN/control"
    mv saida/pronto/origens-launcher_*.deb "$E/"; dpkg-deb --root-owner-group -b "$D" saida/pronto/OrigensLauncher-Linux.deb; tar -C "$P" -czf saida/pronto/OrigensLauncher-Linux.tar.gz "Origens Launcher";;
esac
ls -la saida/pronto
