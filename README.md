# Crasha Pacotador

Mod **Fabric server-side** para Minecraft **1.21.4** com comandos de brincadeira para operadores, um anti-cheat básico e uma defesa simples contra excesso de pacotes (bots/DDoS).

> Só roda em **servidor dedicado**. Os jogadores não precisam instalar nada.

## Requisitos

| Item | Versão |
|---|---|
| Minecraft | 1.21.4 |
| Fabric Loader | 0.16.13 ou mais novo |
| Fabric API | 0.119.2+1.21.4 |
| Java | 21 |

## Instalação

1. Compile (veja abaixo) ou baixe o `.jar` em *Releases*.
2. Copie `crasha-pacotador-<versão>.jar` e a Fabric API para a pasta `mods/` do servidor.
3. Reinicie o servidor.

## Comandos

Todos exigem **nível de operador 4**.

| Comando | O que faz |
|---|---|
| `/herobrine`, `/haunted`, `/fakeend`, `/disco`, `/tornado`, `/rocket`, `/skyfall`, `/slimeflood`, `/glitch` `<jogador>` | Efeitos de brincadeira no jogador alvo |
| `/lagar <jogador>`, `/crashar <jogador>` | Simulam lag ou derrubam o cliente do jogador alvo |
| `/cadeira <jogador>`, `/liberarcadeira <jogador>` | Prende / solta o jogador numa "cadeira" |
| `/prision <jogador>`, `/freeprision <jogador>` | Prende / solta o jogador numa cela |
| `/seen <jogador>` | Mostra IP, ping, cliente, mods e histórico de violações do jogador (dado pessoal: use com consentimento) |
| `/anticheat enable\|disable` | Liga / desliga o anti-cheat |
| `/anticheat notifications enable\|disable` | Avisos do anti-cheat para operadores |
| `/anticheat ddosdefense enable\|disable` | Modo de defesa contra excesso de pacotes |
| `/anticheat status`, `/anticheat log` | Estado atual e violações recentes |

Use os comandos de brincadeira só com quem topou a brincadeira.

## Compilar

```bash
./gradlew build        # Windows: gradlew.bat build
```

O `.jar` sai em `build/libs/`.

## Licença

[CC0 1.0](LICENSE) — domínio público.
