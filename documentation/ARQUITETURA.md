# Arquitetura

## Visão geral

`NetworkCore` (classe principal) apenas cria os serviços, registra comandos e ouvintes e coordena o reload. Cada recurso vive em um pacote próprio, dependendo de interfaces pequenas.

| Pacote | Responsabilidade |
|---|---|
| `message` | `MessageService`: carrega `messages.yml`, converte MiniMessage, resolve `<prefix>` |
| `teleport` | `LocationService` (spawn/warps em `data/locations.yml`) e `TeleportService` (espera, cancelamento) |
| `menu` | `ModeMenu` (menu de baú) e `JoinItemListener` (bússola marcada com PersistentDataContainer) |
| `rank` | `RankProvider` (interface), `LuckPermsRankProvider`, `NoOpRankProvider`, `RankListener` (chat e TAB) |
| `economy` | `EconomyService` (interface) e `YamlEconomyService` (`data/economy.yml`) |
| `mission` | `MissionManager`, `MissionListener`, `MissionDefinition`, `MissionType` (`data/missions.yml`) |
| `event` | `AnnouncementService` (avisos e eventos agendados) e `ScheduleService` (horário de funcionamento) |
| `platform` | `PlatformDetector` (Bedrock pelo prefixo do Floodgate) |
| `listener` | `JoinListener` (entrada, saída, respawn) |
| `command` | Executores com tab-complete |
| `util` | `YamlStore` (persistência), `TimeUtil` |

## Decisões

- **LuckPerms opcional:** o restante do plugin só conhece `RankProvider`. As classes do LuckPerms são carregadas apenas se o plugin estiver ativo (`softdepend`), então o NetworkCore roda sem ele.
- **Sem Vault por enquanto:** a economia própria cobre missões e comandos. Para integrar depois, implemente um provedor do Vault que delegue a `EconomyService`.
- **Floodgate sem dependência de API:** a detecção usa o prefixo de nome configurável, evitando uma dependência extra e quebras de versão.
- **Persistência:** dados em memória/YAML na thread principal; só a escrita em disco é assíncrona (com ordenação por sequência). No desligamento a gravação é síncrona.
- **Economia inteira:** `long` em "moedas", sem ponto flutuante.
- **Compatibilidade Paper:** `api-version` baixo no `plugin.yml` para carregar em servidores 26.1+; a compilação usa a API mais recente via intervalo de versões no `pom.xml`.

## Como expandir

- **Novo tipo de missão:** adicione o valor em `MissionType`, um ouvinte em `MissionListener` chamando `addProgress`, e use o tipo no `config.yml`.
- **Novo modo no menu:** adicione uma entrada em `menu.modes` (slot, material, warp) e crie o warp com `/setwarp`.
- **Nova economia (ex.: SQL/Vault):** implemente `EconomyService` e troque a instância em `NetworkCore#onEnable`.
- **Minigames/SkyBlock/Survival em instâncias separadas:** ao crescer, separe em servidores com proxy (Velocity); o NetworkCore pode ser reaproveitado em cada um.
