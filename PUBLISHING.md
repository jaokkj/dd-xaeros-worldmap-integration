# Metadados de publicação — DD & Xaero’s World Map Integration

Use estas informações ao publicar o mod (Modrinth, CurseForge, GitHub Releases ou distribuição
própria). O projeto ainda não foi publicado.

## Identificação

| Campo | Valor |
|---|---|
| Nome | DD & Xaero’s World Map Integration |
| Nome técnico / arquivo | `ddworldmapintegration` / `dd-xaeros-worldmap-integration-1.1.1.jar` |
| Mod ID | `ddworldmapintegration` |
| Versão | `1.1.1` |
| Autor | wxsilv4 |
| Licença | MIT — Copyright (c) 2026 wxsilv4 |
| Tipo de projeto | Addon de integração (cliente + servidor) |
| Loader / jogo | Forge 47.x — Minecraft 1.20.1 — Java 17 |
| Protocolo de rede | v2 (inalterado; cliente e servidor devem usar a mesma versão do mod) |
| Projeto relacionado | `DD & Xaero’s Minimap Integration` (`ddminimaphud`) — opcional, não é dependência |

## Descrição curta

- **pt-BR:** Mostra no Xaero’s World Map o tipo e o nível base da dificuldade do Dungeon Difficulty
  em uma tooltip ao passar o mouse sobre uma dungeon confirmada pelo servidor. Sem indicador
  permanente no marcador do jogador e sem coloração de áreas.
- **en-US:** Displays the current Dungeon Difficulty area type and base level on Xaero’s World Map
  in a hover tooltip over a dungeon confirmed by the server. No permanent indicator at the player
  marker and no area coloring.

## Dependências para publicação

| Dependência | Versão | Obrigatória | Lado | Observação |
|---|---|---|---|---|
| Forge | `47.x` (`[47,)`) | sim | ambos | compilado contra 47.2.0 |
| Minecraft | `1.20.1` (`[1.20.1,1.21)`) | sim | ambos | |
| Dungeon Difficulty | `3.8.0+1.20.1` (`[3.8.0,3.9.0)`) | sim | ambos | consultas de área no servidor lógico |
| Xaero’s World Map | `1.47.0` Forge 1.20.1 | opcional | cliente | integração validada só nessa versão; sem ele/outra versão, a tooltip no mapa é desativada com aviso no log |
| XaeroLib | `1.7.3` | não declarar | cliente | já vem embutido no JAR do Xaero’s World Map via JarJar; usado só como `compileOnly` no build |
| Xaero’s Minimap / `ddminimaphud` | — | não | — | não são necessários |

## Instalação (texto para a página de publicação)

1. Instale o Forge 47.x para Minecraft 1.20.1 (Java 17).
2. Coloque `dd-xaeros-worldmap-integration-1.1.1.jar` e `Dungeon Difficulty 3.8.0+1.20.1` na pasta
   `mods/` do servidor (se houver) e de cada cliente.
3. Nos clientes, instale também o `Xaero’s World Map 1.47.0` para Forge 1.20.1. O Xaero’s Minimap
   não é necessário.
4. Abra o mapa em tela cheia do Xaero’s World Map e passe o mouse sobre uma dungeon reconhecida pelo
   Dungeon Difficulty (com o chunk correspondente já carregado no servidor): a tooltip nativa do
   mapa mostra o tipo e o nível. Fora dos blocos pertencentes à estrutura confirmada, a tooltip não
   aparece.

## Novidades da 1.1.1

- Removido o indicador permanente de dificuldade que aparecia abaixo da seta/marcador do jogador no
  World Map (renderizador do marcador, elemento/provedor/leitor/contexto correspondentes e serviço
  de sincronização do indicador).
- Mantida somente a tooltip sob o cursor, com detecção por bloco X/Z dentro dos limites confirmados
  da estrutura (até o último bloco, sem estender pelo chunk inteiro).
- Protocolo de rede (canal/versão/formato das mensagens), limites de solicitações, cache e consulta
  segura que não carrega chunks permanecem inalterados.
- Os JARs das versões `1.0.0` e `1.1.0` não são sobrescritos.

## Passos sugeridos para teste em jogo (ainda não executado)

1. Iniciar um mundo singleplayer ou servidor dedicado 1.20.1 Forge 47.2.0 com Dungeon Difficulty
   3.8.0+1.20.1 e o JAR 1.1.1; no cliente, com Xaero’s World Map 1.47.0.
2. Confirmar no log a mensagem de registro do renderizador de tooltip no World Map (`1.47.0`).
3. Abrir o mapa em tela cheia (`M`) e confirmar que **não** existe linha de dificuldade permanente
   abaixo do marcador do jogador.
4. Passar o mouse sobre uma dungeon/estrutura reconhecida pelo DD (com o chunk carregado no
   servidor, por exemplo perto do jogador) e confirmar a tooltip `Dungeon — nível N`; mover para fora
   dos blocos da estrutura e confirmar que a tooltip some, inclusive verificando o último bloco da
   caixa da estrutura.
5. Mover o mouse para uma área explorada distante cujo chunk esteja descarregado no servidor e
   confirmar que nenhuma tooltip incorreta aparece; verificar que o servidor não carrega chunks
   (logs/desempenho).
6. Testar arrastar/zoom/clique direito com o cursor sobre a dungeon e confirmar que os controles
   normais do mapa e a tooltip de waypoints/jogadores continuam funcionando.
7. Testar em servidor dedicado (outro cliente conectado) para validar a tooltip request/response
   S ↔ C; confirmar que cliente e servidor usam 1.1.1.
8. Retirar o Xaero’s World Map (ou trocar por outra versão) e confirmar que o jogo inicia sem crash,
   com aviso claro no log e sem tooltip no mapa.

## Checklist antes de publicar

- [ ] `./gradlew build` sem erros e JAR em `build/libs/dd-xaeros-worldmap-integration-1.1.1.jar`
      (sem sobrescrever `1.0.0` e `1.1.0`).
- [ ] Conferir que o JAR não contém classes de terceiros (Dungeon Difficulty, Xaero’s World Map,
      XaeroLib, Minecraft/Forge, `ddminimaphud`).
- [ ] Validar os passos de teste em jogo acima (esta versão foi apenas compilada, não executada no
      Minecraft).
- [ ] Anexar `LICENSE` (MIT, 2026 wxsilv4) na página de publicação e no repositório.
