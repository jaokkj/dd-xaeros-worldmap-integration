# DD & Xaero’s World Map Integration (`ddworldmapintegration`)

Mod independente para **Minecraft 1.20.1 / Forge 47.x / Java 17** que integra o **Dungeon Difficulty**
ao **Xaero’s World Map**:

- **Tooltip sob o cursor:** ao passar o mouse sobre uma estrutura/dungeon confirmada pelo servidor,
  o mapa exibe sua tooltip nativa de hover com o tipo e o nível — por exemplo: `Dungeon — nível 4`.
- **Coloração opcional das áreas:** quando ativada na configuração do cliente, desenha uma
  sobreposição translúcida **somente dentro dos limites reais**
  (`StructureStart.getBoundingBox()`) das dungeons confirmadas pelo servidor, com cor derivada do
  nível de dificuldade e o **nome localizado do tipo de estrutura** no centro da área.

A consulta é feita **no servidor lógico** (singleplayer: servidor integrado; multiplayer: servidor
dedicado) e sincronizada ao cliente por pacotes próprios do mod. O addon do Xaero’s Minimap
(`ddminimaphud`) **não** é dependência e pode ser usado em paralelo; os dois projetos geram JARs
separados. **Não há indicador permanente junto ao marcador do jogador e não há registro de
highlighters do World Map.**

- **Autor:** wxsilv4
- **Licença:** [MIT](LICENSE) — Copyright (c) 2026 wxsilv4
- **Versão atual:** `1.2.0` (os JARs `1.0.0`, `1.1.0`, `1.1.1` e `1.2.0-alpha.1` anteriores são preservados)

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

Nenhuma biblioteca externa de configuração foi adicionada: a tela usa o mecanismo do próprio
Forge 47.2.0 (`ConfigScreenHandler.ConfigScreenFactory` + `ModLoadingContext.registerExtensionPoint`).

Declarado em `src/main/resources/META-INF/mods.toml`:
- `dungeon_difficulty`: obrigatório, `[3.8.0,3.9.0)`, `side = BOTH`, `ordering = AFTER`;
- `xaeroworldmap`: opcional, `side = CLIENT`, `ordering = AFTER` (a versão exata `1.47.0` é checada em
  tempo de execução; qualquer outra versão desativa a tooltip e a coloração no mapa, com aviso no log);
- `forge`: `[47,)`; `minecraft`: `[1.20.1,1.21)`.

> As classes usadas do Dungeon Difficulty e do Xaero’s World Map são **internas** (não há API pública
> estável documentada nessas versões). O mod está fixado nessas versões; veja *Limitações*.

> **Protocolo de rede v3:** o canal `ddworldmapintegration:main` usa as mensagens de tooltip
> (ids 1 e 2) e de sincronização de áreas (ids 3 e 4). Clientes e servidores devem usar a mesma
> versão do mod (`1.2.0`).

## Configuração no jogo (tela do Forge)

A coloração pode ser configurada **sem editar arquivos** pela lista de mods do Forge:

1. No menu principal ou no menu de pausa, abra **Mods**.
2. Selecione **DD & Xaero's World Map Integration**.
3. Clique no botão **Config** (fornecido pelo Forge porque o mod registra
   `ConfigScreenHandler.ConfigScreenFactory`).
4. Na tela **Coloração das dungeons / Dungeon Coloring**:
   - **Coloração das dungeons / Dungeon coloring** — botão que alterna **Ligada / Desligada**
     (`enabled`, padrão **Desligada**);
   - **Opacidade / Opacity** — controle deslizante de **5% a 35%** (`opacity`, padrão **15%**);
   - **Salvar / Save** — grava a configuração e **aplica imediatamente**, sem reiniciar o jogo;
   - **Cancelar / Cancel** (ou `ESC`) — fecha descartando alterações não salvas.
5. Os textos da tela aparecem em **português do Brasil (`pt_br`)** e **inglês (`en_us`)** conforme o
   idioma do jogo.

Os valores também continuam disponíveis no arquivo gerado pelo Forge
`config/ddworldmapintegration-client.toml` (`[dungeon_coloring] enabled` e `opacity`). Limites e
valores de fallback são os mesmos: `enabled = false` por padrão, `opacity` limitada a `[0.05, 0.35]`
com fallback `0.15`. Ao salvar com a coloração desligada, o renderizador para de desenhar
sobreposição e rótulos e o controlador limpa cache/viewport/pendências; ao ligar, a sincronização
das áreas recomeça no próximo tick com o mapa aberto.

### Escala visual de cores por nível

A cor representa o nível de dificuldade da área confirmada (fácil → difícil); a opacidade é o valor
configurado em `opacity`:

| Nível | Cor | RGB aproximado |
|---|---|---|
| 1 | verde | `#33CC4D` |
| 2 | amarelo | `#E6D933` |
| 3 | laranja | `#FF8C26` |
| 4 | vermelho | `#F24033` |
| 5 | magenta | `#CC40D9` |
| ≥ 6 | violeta/azul | `#7340F2` |

Níveis menores que 1 usam a cor do nível 1 e maiores que 6 usam a cor do nível 6.

### Nome da dungeon no centro da área

- O nome é derivado do **tipo de estrutura** registrado (`AreaEntry.structureId`, ex.:
  `minecraft:simple_dungeon`), que o servidor já enviava na sincronização de áreas; ele **não** é
  tratado como nome único de uma instância (`matchId` continua sem papel de identidade de
  instância/limite).
- O Minecraft 1.20.1 vanilla **não possui** chaves de tradução `structure.*` em `en_us`/`pt_br`.
  O mod verifica `I18n.exists("structure." + namespace + "." + path)` (mesma convenção do
  `LanguageUtil` do Dungeon Difficulty; pode ser fornecida por resource pack/modpack) e, se existir,
  usa `Component.translatable(...)`.
- Sem tradução, usa o fallback legível a partir do identificador registrado: remove o namespace e
  capitaliza as palavras de `_`, `-`, `/` ou `.` — por exemplo, `minecraft:simple_dungeon` →
  `Simple Dungeon`, `minecraft:pillager_outpost` → `Pillager Outpost`.
- O rótulo é centralizado nos limites reais da área (`(min + max + 1) / 2`, com a mesma conversão de
  dimensão/zoom/posição da sobreposição), desenhado em branco com **sombra** (contraste) e escala
  `1,25 × screenSizeBasedScale`.
- **Ocultação em áreas pequenas:** o nome só é desenhado se a área, na escala/zoom atual, comportar
  o texto com margem de 4 unidades de mapa em cada lado; caso contrário é omitido. A área colorida
  **não** é ampliada para caber o texto.
- O rótulo é desenhado na mesma ordem `-100` da sobreposição: sobre os tiles do mapa e **abaixo** de
  waypoints, jogadores, claims, seta do jogador, textos, botões e da tooltip nativa.
- Com a coloração desligada (`enabled = false`), **nem a sobreposição nem o rótulo** são desenhados;
  a tooltip do cursor continua funcionando normalmente.

## Instalação

1. Compile o projeto (veja *Build*) e use `build/libs/dd-xaeros-worldmap-integration-1.2.0.jar`.
   Os JARs `1.0.0`, `1.1.0`, `1.1.1` e `1.2.0-alpha.1`, se presentes em `build/libs`, não são
   sobrescritos.
2. **Servidor dedicado:** coloque o JAR 1.2.0 em `mods/` junto com o Dungeon Difficulty 3.8.0+1.20.1.
   O Xaero’s World Map não é necessário no servidor.
3. **Clientes:** coloque o JAR 1.2.0 em `mods/` junto com o Dungeon Difficulty 3.8.0+1.20.1 e o
   Xaero’s World Map 1.47.0. O XaeroLib é carregado automaticamente pelo JarJar do World Map.
4. Não é necessário instalar o addon do Minimap (`ddminimaphud`) nem o Xaero’s Minimap. Nenhum
   arquivo de configuração do modpack, do Dungeon Difficulty ou do Xaero é alterado.

## Funcionamento

### Tooltip sob o cursor (preservada)

- Enquanto a tela do mapa em tela cheia (`xaero.map.gui.GuiMap`) está aberta, o
  `DungeonTooltipRenderer` captura a cada frame a posição do mundo sob o cursor fornecida pelo
  World Map em `ElementRenderInfo`: `mouseX`, `mouseZ` (convertidos em bloco X/Z com `floor`) e
  `mapDimension`. Com `GuiMap.hiddenUI` ativo, o cursor é ignorado.
- O cliente não consulta o Dungeon Difficulty: pergunta ao servidor pela posição (bloco X/Z +
  dimensão) quando necessário. Controle: só com `GuiMap` aberta; ignora posições repetidas; no
  máximo 1 consulta em andamento (guarda só a posição mais recente, sem fila); máximo 4
  solicitações/s com intervalo mínimo de 250 ms; timeout de 3 s; `requestId` e posição/dimensão
  associados (respostas atrasadas são descartadas); cache LRU de 64 posições com TTL de 10 s
  (positivo e negativo); limpeza ao fechar o mapa, trocar de dimensão ou desconectar.
- No servidor, `ServerHoverService` valida jogador, dimensão, coordenadas e limite independente de
  6 solicitações/s por jogador; nunca carrega/gera chunks (usa `getChunkNow` no chunk do cursor e
  nos chunks de início referenciados); responde positivo somente se o DD devolver dificuldade
  válida com `match.scope() == STRUCTURE`; cache LRU de 256 posições com TTL de 10 s.
- A detecção é **por bloco X/Z** (inclusive o último bloco da caixa da estrutura), nunca pelo chunk
  inteiro; a tooltip é a nativa do World Map (`ElementReader.getTooltip` → `Tooltip.drawBox`),
  usando a chave `gui.ddworldmapintegration.difficulty` (`pt_br`/`en_us`) e o fallback legível de
  `difficulty.type().name`. O elemento auxiliar usa ordem `-10`, não intercepta cliques e cede
  prioridade a waypoints/jogadores.

### Índice de dungeons no servidor

- **Descoberta sem varredura e sem carregar chunks:** em `ChunkEvent.Load` de um chunk do servidor,
  o `ServerAreaService` lê `chunk.getAllStarts()` (estruturas cujo início está naquele chunk já
  carregado), ignora `StructureStart` inválidos e obtém o ID do tipo via
  `level.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(structure)`. Cada candidato
  guarda a `BoundingBox` real (X/Y/Z) e o chunk de início.
- A confirmação roda no tick do servidor, no máximo **4 candidatos por tick**. Só ocorre se o chunk
  de avaliação e todos os chunks de início referenciados por ele já estiverem carregados
  (`ServerChunkCache.getChunkNow(...)`, que não carrega/gera). Escolhe-se um ponto 3D dentro da
  caixa real (interseção com um chunk já carregado) e consulta-se o DD:
  `PatternMatching.LocationData.create(level, pos)` + `PatternMatching.getDifficultyResult(...)`.
- A área só é confirmada se `difficulty.isValid()`, `match.scope() == STRUCTURE` **e**
  `matchId()` for igual ao ID do tipo daquela `StructureStart`. O tipo/nível associados ao
  `BoundingBox` vêm de `difficulty.type().name`, `typeTranslationKey()` e `level()`. Nunca se usa
  `matchId()` como área, nem se estimam retângulos, nem se pintam chunks inteiros por aproximação.
- **Limites do índice:** LRU com no máximo **1.024 áreas**; TTL de **300 s**; entradas com menos de
  30 s para expirar são revalidadas enquanto o chunk de avaliação e os referenciados continuarem
  carregados (se os chunks descarregarem, a entrada expira e é removida). Fila pendente limitada a
  1.024 itens; estruturas cuja caixa abrange mais de 128 chunks só são tentadas pelo chunk de
  início (sem varredura ampla). Tudo é limpo ao desligar o servidor; entradas por jogador são
  removidas no logout.
- Chunks nunca carregados enquanto o mod estava ativo não geram entradas: essas áreas ficam sem cor
  e sem tooltip.

### Sincronização e cache das áreas no cliente

- O `DungeonAreaRenderer` calcula a viewport visível em blocos do mapa a partir de
  `ElementRenderInfo` (`renderPos`, `mapDimension`, `scale`, dimensões da janela) com margem de
  **96 blocos**, e informa o `DungeonAreaController`.
- Com a coloração ativada e a `GuiMap` aberta, o cliente envia `AreaSyncRequestPacket` (dimensão +
  retângulo X/Z da viewport) somente quando necessário: primeira sincronização, mudança de dimensão,
  centro da viewport moveu mais de **64 blocos** ou passaram **10 s** desde a última sincronização
  bem-sucedida. Intervalo mínimo entre envios: **2 s**; no máximo **1 solicitação em andamento**
  (timeout de 3 s); respostas fora de ordem ou de outra solicitação/retângulo são descartadas.
- O servidor limita a **2 solicitações de sincronização por segundo por jogador** (excedentes são
  ignorados), filtra apenas o índice em memória (nunca carrega chunks) e responde no máximo **256
  áreas** que intersectam a viewport (as mais próximas do centro; flag `truncated`). Cada entrada
  leva o TTL restante em segundos.
- Cache do cliente: **LRU de 512 áreas** (`dimensão + tipo + caixa X/Z`), expiração por entrada
  limitada ao TTL restante enviado pelo servidor (máximo 600 s no cliente; servidor usa 300 s). Se a
  resposta não estiver truncada, entradas antigas da mesma dimensão dentro do retângulo pedido que
  não vieram na resposta são removidas.
- Ao trocar a dimensão visualizada, o jogador trocar de dimensão, desativar a coloração ou
  desconectar, o cache, a viewport e a solicitação em andamento são descartados.
- O servidor envia somente áreas já confirmadas pelo DD; nenhum chunk é carregado ou gerado para
  localizar ou colorir dungeons.

### Renderização da coloração e do rótulo

- `DungeonAreaRenderer` (`ElementRenderer`, ordem `-100`, `shouldBeDimScaled() == true`) é
  registrado em `WorldMap.mapElementRenderHandler` junto com o renderizador da tooltip.
- Para cada área da dimensão visualizada que intersecta a viewport, o `DungeonAreaReader` usa o
  centro real da caixa X/Z inclusiva (`(min + max + 1) / 2`) e aplica a conversão de dimensão do
  mapa quando a dimensão da área difere da dimensão atual do jogador (mesmo critério de
  `PlayerTrackerMapElementReader`: `mapDimDiv = backgroundCoordinateScale /
  renderEntityDimensionScale`). O World Map divide pela escala de dimensão do jogador
  (`shouldBeDimScaled`) e aplica zoom/posição/pose.
- No `renderElement`, após `translate(partialX, partialY)`, o retângulo é desenhado no espaço
  local com largura `(maxX - minX + 1) * renderInfo.scale` e altura
  `(maxZ - minZ + 1) * renderInfo.scale`, usando o buffer `CustomRenderTypes.MAP_COLOR_OVERLAY`
  (`vertex(matrix,...).color(r,g,b,opacity).endVertex()`). Em seguida, o rótulo localizado é
  desenhado centralizado com `Font.drawInBatch(...)` (sombra, `LightTexture.FULL_BRIGHT`) se
  couber na área; o buffer é finalizado no `postRender`.
- A ordem negativa garante que a sobreposição e o rótulo fiquem sobre os tiles do mapa e abaixo de
  waypoints, jogadores, claims, seta do jogador, textos e botões; a tooltip é desenhada ao final
  pelo `GuiMap`.

## APIs confirmadas e utilizadas

### Xaero’s World Map `1.47.0` (Forge 1.20.1)

- `xaero.map.WorldMap`: `loaded`, `mapElementRenderHandler`.
- `xaero.map.element.MapElementRenderHandler.add(ElementRenderer<?, ?, ?>)`.
- `xaero.map.element.render.ElementRenderer`, `ElementRenderProvider`, `ElementReader`,
  `ElementRenderInfo` (`mouseX`, `mouseZ`, `mapDimension`, `renderPos`, `scale`,
  `backgroundCoordinateScale`, `renderEntityDimensionScale`), `ElementRenderLocation.WORLD_MAP`.
- `ElementReader.getTooltip(...)` → `xaero.lib.client.gui.widget.Tooltip(Component)` /
  `Tooltip.drawBox(...)`; `xaero.map.gui.GuiMap.hiddenUI`.
- `xaero.map.graphics.CustomRenderTypes.MAP_COLOR_OVERLAY`; `VertexConsumer.vertex(Matrix4f, float,
  float, float)`, `color(float, float, float, float)`, `endVertex()`;
  `MultiBufferSource.BufferSource.getBuffer(RenderType)` / `endBatch()`.
- O `HighlighterRegistry` **não** é usado (fechado por `WorldMapSession.init(...)` com `end()`).

### Minecraft/Forge 1.20.1

- Descoberta e segurança de chunks: `net.minecraftforge.event.level.ChunkEvent.Load` (`getLevel()`,
  `getChunk()`), `ChunkAccess.getAllStarts()`, `StructureStart.getBoundingBox()/getStructure()/isValid()`,
  `Registry.getKey(Structure)`, `ServerChunkCache.getChunkNow(int, int)`,
  `ChunkAccess.getAllReferences()`, `ChunkPos.getX/Z(long)`,
  `StructureManager.startsForStructure(ChunkPos, Predicate)`.
- `MinecraftServer.getLevel(ResourceKey<Level>)`, `ResourceLocation.tryParse(String)`.
- Configuração do cliente: `ForgeConfigSpec`/`ForgeConfigSpec.Builder` (`define`, `defineInRange`,
  `save()`), `ForgeConfigSpec.BooleanValue`/`DoubleValue` (`get()`, `set()`),
  `ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, spec, "ddworldmapintegration-client.toml")`.
- Tela de configuração na lista de mods: `net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory`
  (`BiFunction<Minecraft, Screen, Screen>`) e
  `ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class, ...)`.
  Widgets vanilla: `Screen`, `Button.builder`, `AbstractSliderButton` (`updateMessage`, `applyValue`).
- Nome da estrutura: `net.minecraft.client.resources.language.I18n.exists(String)` e
  `Component.translatable(String)`/`Component.literal(String)`. O Minecraft 1.20.1 vanilla não tem
  chaves `structure.*` em `en_us`/`pt_br`; a convenção `structure.<namespace>.<path>` é a mesma do
  `LanguageUtil` do DD e só é usada se a chave existir.

### Dungeon Difficulty `3.8.0+1.20.1` (Forge)

- `PatternMatching.LocationData.create(ServerLevel, BlockPos)`;
- `PatternMatching.getDifficultyResult(LocationData, @Nullable ResourceLocation, ScalingGoal, ServerLevel)`;
- `DifficultySearchResult.difficulty()`, `match()`, `matchId()`;
- `LocationData.Match.scope()` (`DIMENSION`/`BIOME`/`STRUCTURE`);
- `Difficulty`: `type().name`, `level()`, `isValid()`, `typeTranslationKey()`;
- `ScalingGoal.ENTITY`.

## Build

Requisitos: JDK 17 e internet (Maven do Forge/Minecraft e Maven do Modrinth).

```bat
gradlew.bat build
```

- JAR gerado: `build/libs/dd-xaeros-worldmap-integration-1.2.0.jar`.
- Os JARs `1.0.0`, `1.1.0`, `1.1.1` e `1.2.0-alpha.1` existentes em `build/libs` são preservados
  (não use `clean` se quiser mantê-los).
- Dungeon Difficulty e Xaero’s World Map são baixados do Maven do Modrinth
  (`https://api.modrinth.com/maven`) **apenas como `compileOnly`**.
- A tarefa Gradle `extractXaeroLib` extrai `META-INF/jarjar/xaerolib-forge-1.20.1-1.7.3.jar` do JAR
  do World Map para `build/xaerolib/`, usado **apenas como `compileOnly`**.
- Nenhum JAR de Minecraft, Forge, Dungeon Difficulty, Xaero’s World Map, XaeroLib ou do addon do
  Minimap é incluído, sombreado, reempacotado ou redistribuído no JAR final (o build não usa JarJar).

## Limitações

- **Cobertura depende de chunks já carregados/confirmados pelo servidor:** a coloração, o rótulo e a
  tooltip só existem para estruturas descobertas em chunks que foram carregados enquanto o mod
  estava ativo e cuja confirmação foi possível sem carregar chunks. Áreas exploradas distantes cujos
  chunks nunca foram carregados (ou cujos chunks de início referenciados não estavam carregados)
  ficam sem cor, sem rótulo e sem tooltip. Nada é aproximado ou inventado.
- **Não testado em jogo nesta etapa:** tela de configuração, alinhamento do rótulo, cores, mistura
  de alfa, ocultação em áreas pequenas, tooltip e desempenho foram compilados e inspecionados no
  JAR, mas precisam de validação visual no Minecraft.
- **Estruturas sobrepostas:** cada área confirmada é desenhada com sua própria transparência e
  rótulo; em sobreposição as cores/textos podem se sobrepor. Se o DD devolver `matchId` de outro
  tipo sobreposto, a área não é confirmada.
- **Configuração do DD:** a confirmação usa o resultado do DD em um ponto dentro da caixa real da
  estrutura (zona de estrutura). Configurações muito customizadas com zonas de bioma antes das zonas
  de estrutura podem fazer o DD devolver escopo `BIOME` naquele ponto, e nesse caso a área não é
  colorida (comportamento conservador). Mudanças de config do DD refletem após a revalidação/TTL
  (até 300 s) ou quando o chunk for recarregado.
- **Limites de memória/tráfego:** índice do servidor com 1.024 áreas/TTL 300 s, fila de 1.024
  candidatos, 4 confirmações/tick, respostas com até 256 áreas, 2 sincronizações/s por jogador,
  cache do cliente com 512 áreas e mínimo de 2 s entre solicitações. Estruturas com caixa maior que
  128 chunks não são varridas além do chunk de início. Se a resposta for truncada, parte das áreas
  mais distantes do centro da viewport pode não aparecer naquele ciclo.
- **Cursor 2D:** a tooltip continua baseada no bloco X/Z exato do cursor (sem estender pelo chunk);
  o índice escolhe um Y dentro da caixa real para consultar o DD.
- **Rótulo da estrutura:** usa o nome do tipo de estrutura (não há nome de instância no
  `StructureStart` vanilla); em 1.20.1 vanilla não há tradução `structure.*`, então o fallback
  legível é o padrão. O rótulo é omitido quando a área é pequena demais no zoom atual.
- **Sem indicador do jogador e sem highlighters:** não há linha permanente abaixo do marcador do
  jogador e o `HighlighterRegistry` não é usado.
- **APIs internas:** o World Map 1.47.0 não publica API estável; qualquer atualização pode exigir
  ajustes. A integração só é ativada na versão exata `1.47.0`; em outra versão, tooltip, coloração e
  rótulo são desativados com aviso no log.
- **Compatibilidade:** sem Xaero’s World Map (ou versão diferente de 1.47.0) o mod inicia sem crash
  e sem exibições no mapa; cliente e servidor precisam usar a mesma versão do mod (`1.2.0`,
  protocolo v3).
- **Configuração:** a tela altera apenas a configuração do cliente; o arquivo TOML continua sendo a
  fonte persistida e pode ser editado manualmente (recarregue/reinicie para refletir edições
  externas).

## Testes manuais sugeridos (ainda não executados em jogo)

1. Iniciar singleplayer/servidor dedicado 1.20.1 Forge 47.2.0 com Dungeon Difficulty 3.8.0+1.20.1,
   o JAR 1.2.0 e (no cliente) Xaero’s World Map 1.47.0; confirmar no log o registro dos
   renderizadores de tooltip e coloração.
2. Abrir **Mods → DD & Xaero's World Map Integration → Config**: conferir textos em `pt_br` e
   `en_us`; alternar Ligada/Desligada e opacidade (5%–35%); clicar **Salvar** e confirmar que a
   mudança vale imediatamente sem reiniciar (o TOML também é atualizado); testar **Cancelar/ESC**
   sem salvar; reiniciar o jogo e confirmar a persistência (`enabled = false` e `opacity = 0.15` por
   padrão).
3. Com `enabled = false`, confirmar que **não** há coloração nem rótulo central e que a tooltip
   continua funcionando nos blocos da dungeon.
4. Com `enabled = true`, confirmar a sobreposição exatamente na caixa real da estrutura, em zoom e
   posição variados e em outra dimensão; testar opacidades 5%/15%/35%.
5. Confirmar o rótulo centralizado com o nome do tipo de estrutura (`minecraft:simple_dungeon` →
   `Simple Dungeon`), legível com sombra, sem encobrir tooltip/waypoints/jogadores/setas/textos;
   testar zoom afastado até o rótulo sumir quando a área for pequena demais e confirmar que a área
   não é ampliada; testar estrutura com chave de tradução `structure.*` fornecida por resource pack.
6. Confirmar visualmente a escala de cores (nível 1 verde … ≥6 violeta) e estruturas sobrepostas.
7. Testar fechar/reabrir o mapa, troca de dimensão, desativar a coloração, logout/login e confirmar
   limpeza de cache/pendências; afastar o mapa para chunks descarregados e confirmar ausência de
   cores/rótulos/tooltips incorretas e de carregamento de chunks.
8. Medir FPS, memória e tráfego com muitas áreas no índice (máx. 1 solicitação a cada 2 s por
   cliente e 2/s por jogador no servidor).
