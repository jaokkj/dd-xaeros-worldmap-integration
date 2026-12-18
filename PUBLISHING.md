# Metadados de publicação — DD & Xaero’s World Map Integration

Use estas informações ao publicar o mod (Modrinth, CurseForge, GitHub Releases ou distribuição
própria). O projeto ainda não foi publicado.

## Identificação

| Campo | Valor |
|---|---|
| Nome | DD & Xaero’s World Map Integration |
| Nome técnico / arquivo | `ddworldmapintegration` / `dd-xaeros-worldmap-integration-1.0.0.jar` |
| Mod ID | `ddworldmapintegration` |
| Versão | `1.0.0` |
| Autor | wxsilv4 |
| Licença | MIT — Copyright (c) 2026 wxsilv4 |
| Tipo de projeto | Addon de integração (cliente + servidor) |
| Loader / jogo | Forge 47.x — Minecraft 1.20.1 — Java 17 |
| Projeto relacionado | `DD & Xaero’s Minimap Integration` (`ddminimaphud`) — opcional, não é dependência |

## Descrição curta

- **pt-BR:** Mostra no Xaero’s World Map o tipo e o nível base da dificuldade da área atual do
  Dungeon Difficulty, sincronizados pelo servidor.
- **en-US:** Displays the current Dungeon Difficulty area type and base level on Xaero’s World Map,
  synchronized by the server.

## Dependências para publicação

| Dependência | Versão | Obrigatória | Lado | Observação |
|---|---|---|---|---|
| Forge | `47.x` (`[47,)`) | sim | ambos | compilado contra 47.2.0 |
| Minecraft | `1.20.1` (`[1.20.1,1.21)`) | sim | ambos | |
| Dungeon Difficulty | `3.8.0+1.20.1` (`[3.8.0,3.9.0)`) | sim | ambos | consulta de área no servidor lógico |
| Xaero’s World Map | `1.47.0` Forge 1.20.1 | opcional | cliente | integração validada só nessa versão; sem ele/outra versão, a exibição no mapa é desativada com aviso no log |
| XaeroLib | `1.7.3` | não declarar | cliente | já vem embutido no JAR do Xaero’s World Map via JarJar; usado só como `compileOnly` no build |
| Xaero’s Minimap / `ddminimaphud` | — | não | — | não são necessários |

## Instalação (texto para a página de publicação)

1. Instale o Forge 47.x para Minecraft 1.20.1 (Java 17).
2. Coloque `dd-xaeros-worldmap-integration-1.0.0.jar` e `Dungeon Difficulty 3.8.0+1.20.1` na pasta `mods/`
   do servidor (se houver) e de cada cliente.
3. Nos clientes, instale também o `Xaero’s World Map 1.47.0` para Forge 1.20.1. O Xaero’s Minimap
   não é necessário.
4. Abra o mapa em tela cheia do Xaero’s World Map: a linha com tipo e nível da dificuldade da área
   atual aparece logo abaixo do marcador do jogador quando ele está em uma área/dimensão com
   dificuldade válida.

## Passos sugeridos para teste em jogo (ainda não executado)

1. Iniciar um mundo singleplayer ou servidor dedicado 1.20.1 Forge 47.2.0 com Dungeon Difficulty
   3.8.0+1.20.1 e o JAR do mod; no cliente, com Xaero’s World Map 1.47.0.
2. Confirmar no log a mensagem de registro do elemento no World Map (`1.47.0`).
3. Abrir o mapa em tela cheia (`M`) em uma área com dificuldade (ex.: Overworld em deserto/jungla ou
   uma estrutura de nível 1–3, conforme o config do DD) e verificar a linha abaixo do marcador.
4. Sair da zona (ex.: voltar para um bioma sem dificuldade), confirmar que a linha some; trocar de
   dimensão (Overworld/Nether/End) e confirmar a atualização imediata.
5. Testar em servidor dedicado (outro cliente conectado) para validar a sincronização S → C.
6. Retirar o Xaero’s World Map (ou trocar por outra versão) e confirmar que o jogo inicia sem crash,
   com aviso claro no log e sem a linha no mapa.

## Checklist antes de publicar

- [ ] `./gradlew build` sem erros e JAR em `build/libs/dd-xaeros-worldmap-integration-1.0.0.jar`.
- [ ] Conferir que o JAR não contém classes de terceiros (Dungeon Difficulty, Xaero’s World Map,
      XaeroLib, Minecraft/Forge, `ddminimaphud`).
- [ ] Validar os passos de teste em jogo acima (esta versão foi apenas compilada, não executada no
      Minecraft).
- [ ] Anexar `LICENSE` (MIT, 2026 wxsilv4) na página de publicação e no repositório.
