#!/usr/bin/env bash
# Abre o launcher de verdade, mas numa pasta de mentira (nova a cada vez, em saida): o NeoForge é simulado e o Minecraft não abre.
cd "$(dirname "$0")" || exit 1; [ -f saida/falso.jar ] || ./testa.sh > /dev/null; ./compila.sh > /dev/null || exit 1
J=$(./java.sh); B=$PWD/saida; F=$(mktemp -d "$B/faz-de-conta.XXXX"); mkdir -p "$F/.minecraft"
echo '{"profiles":{},"version":3}' > "$F/.minecraft/launcher_profiles.json"; M=$B/falso.jar
peca(){ printf '{"versao":"%s","url":"file://%s","sha256":"%s","tamanho":%s}' "$1" "$2" "$(sha256sum "$2" | cut -c1-64)" "$(stat -c %s "$2")"; }
printf '{"formato":1,"minecraft":"26.4.1","neoforge":%s,"origens":%s,"novidades":["O botão Entrar no Origens leva direto ao servidor.","Grupo de até seis amigos.","Os Salões de Auren, a primeira masmorra.","A Noite do Eclipse."],"discord":"https://discord.gg/g4EA3fCRra"}' "$(peca 26.4.1.3-beta "$B/falso.jar")" "$(peca 0.28.2 "$M")" > "$F/versao.json"
exec "$J/java" -Dorigens.fonte="file://$F/versao.json" -Dorigens.mc="$F/.minecraft" -Dorigens.dados="$F/.origens" -Dorigens.aberto=false -Dorigens.abrir=/bin/true "$@" -jar "$B/origens-launcher.jar"
