# DD & Xaero’s World Map Integration (`ddworldmapintegration`)

Mod independente para **Minecraft 1.20.1 / Forge 47.x / Java 17** que integra o **Dungeon Difficulty**
ao **Xaero’s World Map** por meio de uma **tooltip sob o cursor**: ao passar o mouse sobre uma
estrutura/dungeon reconhecida pelo Dungeon Difficulty, o mapa exibe sua tooltip nativa de hover com
o tipo e o nível — por exemplo: `Dungeon — nível 4`.

A consulta é feita **no servidor lógico** (singleplayer: servidor integrado; multiplayer: servidor
dedicado) e sincronizada ao cliente por pacotes próprios do mod. O addon do Xaero’s Minimap
(`ddminimaphud`) **não** é dependência e pode ser usado em paralelo; os dois projetos geram JARs
separados. **Não há indicador permanente junto ao marcador do jogador, coloração de áreas nem
registro de highlighters.**

- **Autor:** wxsilv4
- **Licença:** [MIT](LICENSE) — Copyright (c) 2026 wxsilv4
- **Versão atual:** `1.1.1` (os JARs `1.0.0` e `1.1.0` anteriores são preservados separadamente)

## Versões compatíveis e dependências

| Componente | Versão | Obrigatório? | Onde |
|---|---|---|---|
| Minecraft | 1.20.1 | sim | ambos |
| Forge | 47.x (compilado contra 47.2.0) | sim | ambos |
| Java | 17 | sim | ambos |
| Dungeon Difficulty | `3.8.0+1.20.1` (Forge) | **sim** | servidor e clientes |
| Xaero’s World Map | Forge 1.20.1 `1.47.0` (`forge-1.20.1-1.47.0`) | opcional (só cliente) | clientes |
| XaeroLib | `1.7.3` | vem embutido no JAR do World Map (JarJar) | clientes |
| Xaero’s Minimap | qualquer (não é usado por este mod) | não | — |
| Addon `ddminimaphud` | não é usado por este mod | não | — |

Declarado em `src/main/resources/META-INF/mods.toml`:
- `dungeon_difficulty`: obrigatório, `[3.8.0,3.9.0)`, `side = BOTH`, `ordering = AFTER`;
- `xaeroworldmap`: opcional, `side = CLIENT`, `ordering = AFTER` (a versão exata `1.47.0` é checada em
  tempo de execução; qualquer outra versão desativa somente a tooltip no mapa, com aviso no log);
- `forge`: `[47,)`; `minecraft`: `[1.20.1,1.21)`.

> As classes usadas do Dungeon Difficulty e do Xaero’s World Map são **internas** (não há API pública
> estável documentada nessas versões). O mod está fixado nessas versões; veja *Limitações*.

> **Protocolo de rede v2:** o canal `ddworldmapintegration:main`, a versão de protocolo e o formato
> das mensagens não foram alterados nesta versão. O handler da mensagem legada `id 0` (antigo
> snapshot do indicador do jogador) permanece registrado de forma inerte para manter o protocolo
> intacto. Clientes e servidores devem usar a mesma versão do mod.

## Instalação

1. Compile o projeto (veja *Build*) e use `build/libs/dd-xaeros-worldmap-integration-1.1.1.jar`.
   Os JARs `1.0.0` e `1.1.0`, se presentes em `build/libs`, não são sobrescritos.
2. **Servidor dedicado:** coloque o JAR 1.1.1 em `mods/` junto com o Dungeon Difficulty 3.8.0+1.20.1.
   O Xaero’s World Map não é necessário no servidor.
3. **Clientes:** coloque o JAR 1.1.1 em `mods/` junto com o Dungeon Difficulty 3.8.0+1.20.1 e o
   Xaero’s World Map 1.47.0. O XaeroLib é carregado automaticamente pelo JarJar do World Map.
4. Não é necessário instalar o addon do Minimap (`ddminimaphud`) nem o Xaero’s Minimap. Nenhum
   arquivo de configuração do modpack, do Dungeon Difficulty ou do Xaero é alterado.

## Funcionamento

### Cliente

- Enquanto a tela do mapa em tela cheia (`xaero.map.gui.GuiMap`) está aberta, o
  `DungeonTooltipRenderer` captura a cada frame a posição do mundo sob o cursor fornecida pelo
  World Map em `ElementRenderInfo`: `mouseX`, `mouseZ` (coordenadas de mapa da dimensão visualizada,
  convertidas em bloco X/Z com `floor`) e `mapDimension` (dimensão visualizada).
- Com `GuiMap.hiddenUI` ativo (UI oculta), o cursor é ignorado e nenhuma tooltip é exibida.
- O cliente **não consulta o Dungeon Difficulty**. Ele apenas pergunta ao servidor pela posição
  (bloco X/Z + dimensão) quando necessário.
- Controle de solicitações no cliente (`DungeonHoverController`):
  - só processa com a tela `GuiMap` aberta (no tick do cliente, fora de `GuiMap`, a sessão é
    limpa);
  - ignora posições repetidas (mesmo bloco e dimensão);
  - **no máximo 1 consulta em andamento**; se o cursor mudar durante a espera, apenas a posição mais
    recente é guardada e consultada depois da resposta atual (sem fila);
  - **no máximo 4 solicitações por segundo** (janela deslizante de 1 s) e **intervalo mínimo de
    250 ms** entre envios;
  - timeout de 3 s para uma consulta sem resposta (limpa a pendência e tenta de novo respeitando os
    limites);
  - cada solicitação tem `requestId`; respostas com `requestId` diferente do atual, ou com
    dimensão/bloco diferentes da solicitação, são descartadas;
  - **cache LRU de 64 posições** (`dimensão + bloco X/Z`) com resultados positivos e negativos e
    **TTL de 10 s**; enquanto a entrada está válida não há nova solicitação; quando expira, a
    posição atual é consultada de novo (respeitando os limites);
  - ao fechar o mapa, trocar de dimensão (visualizada ou do jogador) ou desconectar, tooltip,
    pendências, consulta em andamento e cache são limpos.
- A tooltip é exibida pelo mecanismo nativo de hover do World Map:
  `ElementReader.getTooltip(...)` devolve `xaero.lib.client.gui.widget.Tooltip(Component)` com a
  linha traduzida; o `GuiMap` chama `Tooltip.drawBox(...)`.
- O elemento de hover (`DungeonTooltipElement`, auxiliar e sem desenho próprio) só é fornecido
  quando o cache atual do cursor tem resultado **positivo** para aquele bloco/dimensão. Ao mover
  para fora do bloco confirmado, ele deixa de existir e a tooltip some no frame seguinte. A
  detecção é **por bloco X/Z** (chave do cache = dimensão + bloco), não por chunk: a tooltip aparece
  somente nos blocos que pertencem à caixa confirmada da estrutura, inclusive o último bloco
  (`blockX <= box.maxX()` / `blockZ <= box.maxZ()`), e não se estende pelo chunk inteiro.
- O elemento usa ordem `-10` (menor prioridade que waypoints/jogadores, que usam ordem 0) e
  `isRightClickValid` retorna `false`: a tooltip não intercepta cliques nem arrasto do mapa; se
  houver um waypoint/jogador sob o cursor, a tooltip dele prevalece.
- Tradução da linha: chave `gui.ddworldmapintegration.difficulty` (`pt_br`: `%1$s — nível %2$s`;
  `en_us`: `%1$s — level %2$s`). O tipo usa a tradução do Dungeon Difficulty
  (`difficulty.type.<código>`) quando existe no idioma do cliente (`I18n.exists`); caso contrário,
  usa um nome legível derivado de `difficulty.type().name` (`boss_dungeon` → `Boss Dungeon`).
- `WorldMapIntegration` espera o World Map terminar de carregar (`WorldMap.loaded` e
  `WorldMap.mapElementRenderHandler != null`), verifica a versão `1.47.0` e registra **uma vez**
  apenas o `DungeonTooltipRenderer`. Se o World Map não estiver instalado, se a versão não for
  `1.47.0` ou se ocorrer erro de linkagem/registro, apenas a tooltip no mapa é desativada com aviso
  claro no log; o mod continua ativo e sem crash.

### Servidor (`ServerHoverService`)

- Valida cada solicitação antes de processar: jogador online/não removido, limite por jogador,
  `dimension` como `ResourceLocation` válida, existência de `ServerLevel` para a dimensão,
  coordenadas dentro de `[-30.000.000, +30.000.000]`.
- Limite independente do cliente: **até 6 solicitações aceitas por segundo por jogador** (janela
  deslizante de 1 s). Excedentes são rejeitados sem executar nenhuma consulta ao Dungeon Difficulty
  (e sem resposta).
- **Nunca carrega nem gera chunks:**
  - o chunk do cursor é obtido apenas com `ServerChunkCache.getChunkNow(cx, cz)` (retorna `null` se
    não estiver carregado; não provoca carregamento);
  - o DD chama internamente `StructureManager.startsForStructure(...)`, que faz
    `level.getChunk(startChunk, STRUCTURE_STARTS)` para os chunks de início referenciados pelo chunk
    do cursor e poderia carregar chunks vizinhos. Por isso o servidor verifica todos os chunks de
    início em `ChunkAccess.getAllReferences()` com `getChunkNow(...)`; se qualquer um não estiver
    carregado, responde negativamente **sem** chamar o DD. Garantidas as condições, `getChunk`
    apenas reutiliza chunks já carregados, sem gerar/carregar nada;
  - se o chunk do cursor não estiver carregado, responde negativo sem consultar o DD e sem colocar
    em cache (para refletir assim que o chunk for carregado).
- Como o cursor do World Map é 2D (X/Z), para cada `StructureStart` retornado por
  `level.structureManager().startsForStructure(new ChunkPos(cx, cz), s -> true)` cuja
  `StructureStart.getBoundingBox()` real contém o X/Z do cursor (limites inclusivos `minX..maxX` e
  `minZ..maxZ`, até o último bloco da estrutura), o servidor escolhe um Y dentro da própria caixa e
  consulta:
  - `PatternMatching.LocationData.create(level, pos)` com `pos = (cursorX, yDaCaixa, cursorZ)`;
  - `PatternMatching.getDifficultyResult(locationData, null, ScalingGoal.ENTITY, level)`.
- Só responde **positivo** se o DD devolver `difficulty.isValid()` **e** `match.scope() == STRUCTURE`;
  nesse caso envia `type().name`, `typeTranslationKey()` e `level()`. Caso contrário, responde
  negativo (tooltip oculta).
- Nunca usa `matchId()` como área, nunca estima retângulos/limites aproximados e nunca considera
  dificuldades de bioma/dimensão para a tooltip.
- **Cache LRU de 256 posições** (`dimensão + bloco X/Z`, compartilhado entre jogadores) com
  resultados positivos e negativos e **TTL de 10 s**; reduz consultas repetidas ao DD.
- Limpeza por jogador em logout e reset no desligamento do servidor.

## APIs confirmadas e utilizadas

### Xaero’s World Map `1.47.0` (Forge 1.20.1)

O JAR `xaeroworldmap-forge-1.20.1-1.47.0.jar` **não** possui pacote `xaero.map.api`, nem sistema de
`InfoDisplay`/HUD configurável como o do Minimap. O sistema interno de **elementos de mapa** é
público no nível de Java e é o ponto de extensão confirmado:

- `xaero.map.WorldMap`: `public static boolean loaded`, `public static MapElementRenderHandler mapElementRenderHandler`.
- `xaero.map.element.MapElementRenderHandler.add(ElementRenderer<?, ?, ?>)`; `render(...)` é chamado
  por `xaero.map.gui.GuiMap.render(...)` a cada frame.
- `xaero.map.element.render.ElementRenderer` (abstrata), `ElementRenderProvider`, `ElementReader`,
  `ElementRenderInfo`, `ElementRenderLocation.WORLD_MAP`.
- `ElementRenderInfo`: campos públicos `mouseX`, `mouseZ`, `mapDimension` (`ResourceKey<Level>`),
  `renderPos` (`Vec3` da câmera), `scale`, `screenSizeBasedScale`.
- `ElementReader`: `isInteractable`, `isHoveredOnMap`, `isOnScreen`, `isRightClickValid`,
  `getTooltip(E, C, boolean)` → `xaero.lib.client.gui.widget.Tooltip`; `Tooltip(Component)` e
  `Tooltip.drawBox(...)` no `xaerolib 1.7.3` embutido.
- `xaero.map.gui.GuiMap.hiddenUI` (`public static boolean`); o `GuiMap` desenha a tooltip do elemento
  em hover via `hoveredElementTooltipHelper(...)` → `Tooltip.drawBox(...)` e só quando não há
  dropdown/outra tooltip/botão pressionado.
- O sistema de highlighters (`HighlighterRegistry`/`AbstractHighlighter`) **não** é usado: o
  registro é fechado por `WorldMapSession.init(...)` (`highlightRegistry.end()` torna a lista
  imutável) e esta versão não colore áreas.

### Minecraft/Forge 1.20.1 — garantia de não carregar chunks

- `net.minecraft.server.level.ServerChunkCache.getChunkNow(int, int)` — retorna `null` se o chunk não
  está carregado; não carrega nem gera.
- `net.minecraft.world.level.chunk.ChunkAccess.getAllReferences()` — mapa de estruturas para os
  chunks de início referenciados pelo chunk.
- `net.minecraft.world.level.ChunkPos.getX(long)` / `getZ(long)`.
- `net.minecraft.world.level.StructureManager.startsForStructure(ChunkPos, Predicate<Structure>)` e
  `StructureStart.getBoundingBox()` / `BoundingBox` (`minX/minY/minZ/maxX/maxY/maxZ`, `isInside`).
- `net.minecraft.server.MinecraftServer.getLevel(ResourceKey<Level>)`;
  `ResourceLocation.tryParse(String)`.

### Dungeon Difficulty `3.8.0+1.20.1` (Forge)

- `PatternMatching.LocationData.create(ServerLevel, BlockPos)`;
- `PatternMatching.getDifficultyResult(LocationData, @Nullable ResourceLocation, ScalingGoal, ServerLevel)`;
- `DifficultySearchResult.difficulty()`, `match()`;
- `LocationData.Match.scope()` (`DIMENSION`/`BIOME`/`STRUCTURE`);
- `Difficulty`: `type().name`, `level()`, `isValid()`, `typeTranslationKey()`;
- `ScalingGoal.ENTITY`.

## Build

Requisitos: JDK 17 e internet (Maven do Forge/Minecraft e Maven do Modrinth).

```bat
gradlew.bat build
```

- JAR gerado: `build/libs/dd-xaeros-worldmap-integration-1.1.1.jar`.
- Os JARs `1.0.0` e `1.1.0` existentes em `build/libs` são preservados (não use `clean` se quiser
  mantê-los).
- Dungeon Difficulty e Xaero’s World Map são baixados do Maven do Modrinth
  (`https://api.modrinth.com/maven`) **apenas como `compileOnly`**.
- A tarefa Gradle `extractXaeroLib` extrai `META-INF/jarjar/xaerolib-forge-1.20.1-1.7.3.jar` do JAR
  do World Map para `build/xaerolib/`, usado **apenas como `compileOnly`**.
- Nenhum JAR de Minecraft, Forge, Dungeon Difficulty, Xaero’s World Map, XaeroLib ou do addon do
  Minimap é incluído, sombreado, reempacotado ou redistribuído no JAR final (o build não usa JarJar).

## Limitações

- **Tooltip só aparece com chunk carregado no servidor:** o servidor nunca carrega nem gera chunks
  para responder ao cursor. A tooltip só pode aparecer quando o chunk do cursor **e** os chunks de
  início de estrutura referenciados por ele já estão carregados no servidor. Áreas exploradas
  distantes no mapa, cujos chunks estejam descarregados no servidor, não exibem tooltip (não há
  dado incorreto; apenas ausência de tooltip).
- **Sem indicador do jogador e sem coloração:** não há linha permanente abaixo do marcador do
  jogador, nem pintura de áreas de dungeon ou registro de highlighters.
- **Cursor 2D:** o World Map fornece X/Z do cursor (sem Y). Para uma coluna X/Z sobre a caixa real
  de uma estrutura carregada, o servidor escolhe um Y dentro dessa caixa para consultar o DD; se
  houver estruturas sobrepostas, vale o primeiro resultado `STRUCTURE` válido na ordem retornada por
  `startsForStructure`. Nada é aproximado ou desenhado com base em `matchId`.
- **Escopo estrito:** só `scope == STRUCTURE` com dificuldade válida gera tooltip; dificuldades de
  bioma/dimensão não são mostradas na tooltip.
- **Cache de 10 s:** mudanças de configuração do DD (reload) podem levar até 10 s para refletir na
  tooltip em cache; o cliente também reconsulta ao expirar a entrada.
- **APIs internas e não documentadas:** o World Map 1.47.0 não publica API estável; atualizações do
  World Map/Dungeon Difficulty podem exigir ajustes. A integração só é ativada na versão exata
  `1.47.0`; em outra versão, a tooltip no mapa é desativada com aviso no log (sem crash).
- **Nível exibido:** `difficulty.level()` (base). `entityLevel()`/`rewardLevel()` não são exibidos;
  `per_player_difficulty` não faz parte do resultado de `PatternMatching`.
- **Avisos do DD:** os títulos/subtítulos nativos do Dungeon Difficulty não são alterados.
- **Compatibilidade:** sem Xaero’s World Map (ou com versão diferente de 1.47.0) o mod inicia e
  permanece ativo (sem exibir tooltip); cliente e servidor precisam usar o mesmo protocolo (v2).
- **Status de verificação:** o projeto foi compilado com sucesso; **não foi executado dentro do
  Minecraft** nesta etapa. O comportamento visual da tooltip, o hover e o posicionamento devem ser
  validados em jogo seguindo os passos de `PUBLISHING.md`.
