# Origens Launcher

Instala e atualiza o **Origens**, mod de Minecraft Java feito por FehPrado.

![O launcher pronto para jogar](tela.jpg)

> O Origens está em **beta fechado** e, por enquanto, só funciona no servidor oficial. Para entrar na fila: [Discord do Origens](https://discord.gg/g4EA3fCRra).

## Baixar

Na página de [versões](https://github.com/FehPrado/origens-launcher/releases/latest):

| Sistema | Arquivo |
|---|---|
| Windows 10 e 11 | `OrigensLauncher-Windows-instalador.exe`, ou o `.zip` para usar sem instalar |
| Ubuntu, Debian, Mint | `OrigensLauncher-Linux.deb` |
| Outros Linux | `OrigensLauncher-Linux.tar.gz` |

O Windows pode avisar que não reconhece o programa, porque ele não tem assinatura digital. Baixe só desta página.

## Como funciona

1. Tenha o Minecraft Java e abra o launcher oficial uma vez.
2. Abra o Origens Launcher e aperte **Instalar**. Ele instala o NeoForge e o mod.
3. Aperte **Jogar**. O launcher oficial abre com o perfil **Origens** escolhido.

### Uso outro launcher

Em **Configurações**, toque em **Outro launcher** e escolha a pasta `mods` da sua instância, com Minecraft 26.4.1 e NeoForge 26.4.1.3-beta.

- **ATLauncher, Prism Launcher e MultiMC:** o botão **Jogar** abre o jogo direto naquela instância.
- **Outros:** escolha também o programa do seu launcher. O **Jogar** abre esse programa, e lá você entra no jogo.

## O que ele não faz

- Não pede, não vê e não guarda conta nem senha. O login fica no launcher oficial.
- Não baixa o Minecraft para quem não tem conta.
- Não mexe nos seus mundos, mods ou outros perfis.
- Só usa arquivos que conferem com a assinatura SHA-256 do `versao.json`.

## Para quem programa

Java 25, sem bibliotecas de fora. `./testa.sh` testa, `./experimenta.sh` abre numa pasta de mentira e `./empacota.sh` faz os programas.

O código está aberto para leitura, mas não tem licença de uso. As fontes Noto seguem a licença OFL 1.1, em `recursos/FONTES-LICENCA.txt`.

*Mod e launcher não oficiais. Não são aprovados nem associados à Mojang ou à Microsoft.*
