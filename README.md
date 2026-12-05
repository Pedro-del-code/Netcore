# NetworkCore

Plugin principal de uma network Minecraft **Java + Bedrock** (crossplay) com Survival, SkyBlock, PvP, Parkour e minigames. Feito para **Paper**, com **GeyserMC + Floodgate** (plugins oficiais, instalados à parte) e **LuckPerms**.

> **Status:** código inicial (v0.1.0). Foi escrito conferindo a documentação oficial da Paper, mas **ainda não foi compilado nem testado em um servidor real**. Siga o checklist de testes abaixo antes de abrir ao público.

## Recursos

| Recurso | O que faz |
|---|---|
| Spawn e warps | `/spawn`, `/setspawn`, `/warp`, `/warps`, `/setwarp`, `/delwarp`; teleporte com espera e cancelamento ao mover |
| Menu de modos | Menu de baú (funciona no Bedrock via Geyser), bússola de acesso e atalho `/modos [modo]` |
| Mensagens | Tudo em `messages.yml` (MiniMessage), recarregável |
| Ranks | Prefixo/sufixo do LuckPerms no chat e no TAB; `/rank` |
| Economia | Moedas inteiras (`/saldo`, `/pagar`, `/eco`), interface `EconomyService` para expandir |
| Missões diárias | 3 tipos reais (quebrar blocos, matar mobs, matar jogadores), sorteio diário, recompensa em moedas |
| Avisos e eventos | Avisos periódicos e eventos por horário/dia (com comandos de console opcionais) |
| Horário | Avisos de fechamento, expulsão após o horário e bloqueio de entrada (06:00–21:00 por padrão) |
| Configuração | `config.yml` e `messages.yml`, com `/networkcore reload` (sem recompilar) |

## Requisitos

- **JDK 25** e **Maven 3.9+** para compilar.
- Servidor **Paper 26.x** (a linha atual exige Java 25).
- Opcionais: LuckPerms, Geyser-Spigot, Floodgate.

## Compilar

```bash
./scripts/build.sh        # Linux/macOS
./scripts/build.ps1       # Windows (PowerShell)
```

O jar sai em `target/NetworkCore-<versão>.jar`. O GitHub Actions (`.github/workflows/build.yml`) também compila a cada push.

## Instalar

Veja [`documentation/INSTALACAO.md`](documentation/INSTALACAO.md) (FalixNodes, Geyser, Floodgate, LuckPerms).

## Estrutura

```
src/main/java/dev/networkcore/   código (um pacote por recurso)
src/main/resources/              plugin.yml, config.yml, messages.yml
config/                          exemplos de apoio (LuckPerms etc.), NÃO lidos pelo plugin
documentation/                   instalação e arquitetura
scripts/                         build.sh / build.ps1
```

Detalhes em [`documentation/ARQUITETURA.md`](documentation/ARQUITETURA.md).

## Comandos e permissões

| Comando | Permissão | Padrão |
|---|---|---|
| `/spawn` | `networkcore.spawn` | todos |
| `/warp`, `/warps` | `networkcore.warp` | todos |
| `/modos [modo]` | `networkcore.menu` | todos |
| `/saldo`, `/pagar` | `networkcore.economy.balance`, `.pay` | todos |
| `/missoes` | `networkcore.missions` | todos |
| `/rank [jogador]` | `networkcore.rank` | todos |
| `/setspawn` | `networkcore.admin.spawn` | op |
| `/setwarp`, `/delwarp` | `networkcore.admin.warp` | op |
| `/eco give\|take\|set` | `networkcore.admin.economy` | op |
| `/networkcore reload\|info` | `networkcore.admin` | op |
| ver saldo de outros | `networkcore.economy.balance.others` | op |
| sem espera no teleporte | `networkcore.teleport.bypass` | op |
| ignorar o horário | `networkcore.schedule.bypass` | op |

## Crossplay (Java + Bedrock)

- O menu usa **somente inventário de baú**; nada de bigorna, placa ou livro.
- Missões, saldo e rank respondem por **chat**, que funciona igual nas duas edições.
- Todo recurso de menu tem alternativa por comando (`/modos survival`).
- Jogadores Bedrock são reconhecidos pelo prefixo do Floodgate (`bedrock.username-prefix`, padrão `.`) e recebem uma dica extra de boas-vindas.

## Limitações conhecidas

- **Missões:** blocos colocados e depois quebrados contam, assim como mobs de spawners e matar o mesmo jogador repetidamente. Contra-medidas ficam para uma versão futura.
- **Horário:** o plugin não liga nem desliga o servidor; isso depende da hospedagem.
- **Economia:** não há integração com Vault ainda (só será necessária se outros plugins precisarem da economia).
- **Capacidade:** 20–50 jogadores simultâneos é uma meta; hospedagem gratuita costuma ter pouca RAM/CPU e pode não aguentar.

## Checklist de testes (antes de abrir ao público)

1. Servidor sobe sem erros e `/networkcore info` mostra versão, Java e plugins detectados.
2. `/setwarp survival` (e os outros), depois `/modos` pelo Java **e** pelo Bedrock.
3. `/setspawn`, morrer e renascer, reentrar no servidor.
4. `/saldo`, `/pagar`, `/eco give`; reiniciar e conferir se o saldo persistiu.
5. `/missoes`, cumprir uma missão e conferir a recompensa.
6. Prefixo do LuckPerms no chat e no TAB (`config/luckperms-setup.txt`).
7. `/networkcore reload` após editar `config.yml` e `messages.yml`.
8. Testar o horário com `schedule.open/close` ajustados para daqui a poucos minutos.

## Licença

Defina a licença do repositório antes de publicar (ex.: MIT).
