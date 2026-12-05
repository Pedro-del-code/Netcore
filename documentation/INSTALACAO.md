# Instalação

> Valide cada passo no seu painel: opções e limites da hospedagem gratuita mudam com frequência.

## 1. Java e Paper

- A linha atual da Paper (26.x) exige **Java 25**. No painel da FalixNodes, escolha a versão de Java/imagem compatível; se só houver versões antigas, use uma versão mais antiga da Paper e ajuste o `pom.xml` (dependência `paper-api`, `maven.compiler.release` e `api-version` no `plugin.yml`).
- Baixe a Paper em <https://papermc.io/downloads> e aceite o EULA (`eula.txt`).

## 2. Plugins (pasta `plugins/`)

| Plugin | Onde baixar | Obrigatório |
|---|---|---|
| NetworkCore | compilado deste repositório | sim |
| LuckPerms | <https://luckperms.net/> | recomendado (ranks) |
| Geyser-Spigot | <https://geysermc.org/download> | para Bedrock |
| Floodgate (Spigot) | <https://geysermc.org/download> | para Bedrock sem conta Java |

Baixe sempre as builds compatíveis com a versão do seu servidor.

## 3. Bedrock (Geyser + Floodgate)

1. Inicie o servidor uma vez com Geyser e Floodgate para gerar as pastas de configuração.
2. No `config.yml` do Geyser: `auth-type: floodgate` e a porta Bedrock (padrão **19132/UDP**).
3. No `config.yml` do Floodgate: mantenha `username-prefix` igual ao `bedrock.username-prefix` do NetworkCore (padrão `.`).
4. **Porta:** o Bedrock usa **UDP**. Verifique no painel se a hospedagem oferece uma porta UDP adicional; sem ela, jogadores Bedrock não conseguem conectar.

## 4. Configuração inicial do NetworkCore

Em jogo, como op:

```
/setspawn
/setwarp survival
/setwarp skyblock
/setwarp pvp
/setwarp parkour
/setwarp minigames
```

Cada warp deve ser criado **na posição onde o jogador chegará** (nos mundos/servidores dos modos). Modos sem warp aparecem como "ainda não disponível".

## 5. Ranks

Use `config/luckperms-setup.txt` como roteiro de comandos do LuckPerms (grupos, pesos, prefixos).

## 6. Horário de funcionamento

`schedule` no `config.yml` avisa e expulsa jogadores fora de 06:00–21:00 (fuso `America/Sao_Paulo` por padrão; ajuste se necessário). Ligar/desligar o servidor nesse horário é feito pelo painel da hospedagem, não pelo plugin. Ops ignoram o horário; para testar com um jogador comum, ajuste `schedule.open/close` ou desative `schedule.enabled`.

## 7. Atualizações

Substitua o jar e reinicie. Ao mudar apenas `config.yml`/`messages.yml`, use `/networkcore reload`. Arquivos novos de config não sobrescrevem os existentes: copie as chaves novas manualmente (o `messages.yml` usa o padrão do jar para chaves ausentes).
