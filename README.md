# DD & Xaero’s World Map Integration (`ddworldmapintegration`)

Mod independente para **Minecraft 1.20.1 / Forge 47.x / Java 17** que integra o **Dungeon Difficulty**
ao **Xaero’s World Map**: ao abrir o mapa em tela cheia, o tipo e o nível base da dificuldade da área
atual do jogador aparecem como uma linha curta de texto logo abaixo do marcador do jogador — por
exemplo: `Dungeon — nível 4`.

A consulta é feita **no servidor lógico** (singleplayer: servidor integrado; multiplayer: servidor
dedicado) com o resultado de área do Dungeon Difficulty 3.8.0 e sincronizada ao cliente por um
pacote próprio do mod. O addon do Xaero’s Minimap (`ddminimaphud`) **não** é dependência e pode ser
usado em paralelo; os dois projetos geram JARs separados.

- **Autor:** wxsilv4
- **Licença:** [MIT](LICENSE) — Copyright (c) 2026 wxsilv4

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
  tempo de execução; qualquer outra versão desativa somente a exibição, com aviso no log);
- `forge`: `[47,)`; `minecraft`: `[1.20.1,1.21)`.

> As classes usadas do Dungeon Difficulty e do Xaero’s World Map são **internas** (não há API pública
> estável documentada nessas versões). O mod está fixado nessas versões; veja *Limitações*.

## Instalação

1. Compile o projeto (veja *Build*) e use `build/libs/dd-xaeros-worldmap-integration-1.0.0.jar`.
2. **Servidor dedicado:** coloque o JAR em `mods/` junto com o Dungeon Difficulty 3.8.0+1.20.1.
   O Xaero’s World Map não é necessário no servidor.
3. **Clientes:** coloque o JAR em `mods/` junto com o Dungeon Difficulty 3.8.0+1.20.1 e o Xaero’s
   World Map 1.47.0. O XaeroLib é carregado automaticamente pelo JarJar do World Map.
4. Não é necessário instalar o addon do Minimap (`ddminimaphud`) nem o Xaero’s Minimap para este mod
   funcionar. Nenhum arquivo de configuração do modpack, do Dungeon Difficulty ou do Xaero é alterado.

## Funcionamento

### Servidor lógico

- `DifficultySyncService` consulta a posição do jogador a cada no máximo **10 ticks (0,5 s)** e
  imediatamente (no tick seguinte) em login, respawn e troca de dimensão.
- Consulta de área (mesma lógica do Dungeon Difficulty):
  - `PatternMatching.LocationData.create(ServerLevel, player.blockPosition())`;
  - `PatternMatching.getDifficultyResult(locationData, null, ScalingGoal.ENTITY, ServerLevel)`.
- Snapshot enviado (`DifficultySyncPacket`, canal `ddworldmapintegration:main`):
  - `difficulty.type().name` e `difficulty.typeTranslationKey()`;
  - **`difficulty.level()`** (nível base; `entityLevel()` não é usado);
  - escopo (`DIMENSION`/`BIOME`/`STRUCTURE`), identificador da zona (`DifficultySearchResult.matchId()`)
    e id da dimensão.
- Se não houver dificuldade válida, é enviado um **estado vazio** que limpa o indicador no cliente.
- O pacote é enviado no login e depois **somente quando** tipo, nível, escopo, identificador da zona
  ou dimensão mudam (comparação do record `DifficultySnapshot`).
- Estado por jogador é removido em logout e no desligamento do servidor.

### Cliente (Xaero’s World Map)

- `ClientDifficultyState` monta e guarda em cache a `Component` da linha:
  - usa a tradução do tipo do Dungeon Difficulty (`difficulty.type.<código>`) quando a chave existe
    no idioma do cliente (`I18n.exists`);
  - se não existir, usa um nome legível derivado de `difficulty.type().name`
    (`boss_dungeon` → `Boss Dungeon`);
  - formato: `%1$s — nível %2$s` (`pt_br`) / `%1$s — level %2$s` (`en_us`).
- `WorldMapIntegration` espera o World Map terminar de carregar (`WorldMap.loaded` e
  `WorldMap.mapElementRenderHandler != null`), verifica a versão `1.47.0` e registra **uma vez** um
  `WorldMapDifficultyRenderer` via `WorldMap.mapElementRenderHandler.add(...)`.
- O renderizador é um `ElementRenderer` do próprio World Map: cria um único elemento ancorado nas
  coordenadas interpoladas do jogador local (mesma conversão de dimensão da seta do jogador) e
  desenha a linha centralizada logo abaixo do marcador, com fonte e sombra do Minecraft.
- Quando o snapshot fica inativo (fora de área com dificuldade), o provider não fornece elemento e o
  indicador desaparece. Com a UI do mapa oculta (`GuiMap.hiddenUI`), o elemento também não é exibido.
- Se o World Map não estiver instalado, se a versão não for `1.47.0` ou se ocorrer erro de
  linkagem/registro, apenas a exibição no mapa é desativada com aviso claro no log; o mod continua
  ativo (consulta/sincronização) e sem crash.
- Não há notificações, toasts, HUD alternativo, waypoints, mapa de calor nem suporte ao Minimap.

## APIs confirmadas e utilizadas

### Xaero’s World Map `1.47.0` (Forge 1.20.1) — investigação

O JAR `xaeroworldmap-forge-1.20.1-1.47.0.jar` **não** possui pacote `xaero.map.api`, nem sistema de
`InfoDisplay`/HUD configurável como o `xaero.hud.minimap.info.InfoDisplay` do Minimap. O que existe é
o sistema interno de **elementos de mapa**, público no nível de Java, usado pelo próprio World Map
para waypoints, jogadores rastreados e claims. APIs confirmadas nos arquivos dessa versão:

- `xaero.map.WorldMap`
  - `public static boolean loaded` (atribuído `true` ao fim de `WorldMap.loadLater()`, depois de
    `mapElementRenderHandler` ser criado);
  - `public static MapElementRenderHandler mapElementRenderHandler` (criado em `loadLater()` com
    `MapElementRenderHandler.Builder.begin().build()` para `ElementRenderLocation.WORLD_MAP`).
- `xaero.map.element.MapElementRenderHandler`
  - `public void add(ElementRenderer<?, ?, ?> renderer)` — registra um renderizador de elemento;
  - `render(...)` é chamado por `xaero.map.gui.GuiMap.render(...)` a cada frame do mapa em tela cheia.
  - Evidência de uso para integração: o `Builder` adiciona `WaypointRenderer`,
    `PlayerTrackerMapElementRenderer` e o renderizador de claims do Open Parties and Claims;
    `xaero.map.mods.minimap.element.RadarRendererWrapperHelper` chama
    `WorldMap.mapElementRenderHandler.add(...)` para integrar o radar do Minimap ao World Map.
- `xaero.map.element.render.ElementRenderer<E, C, R extends ElementRenderer<E, C, R>>` (classe abstrata
  pública; `protected ElementRenderer(C, ElementRenderProvider<E,C>, ElementReader<E,C,R>)`)
  - `public int getOrder()`, `public boolean shouldBeDimScaled()`;
  - `public abstract void preRender(ElementRenderInfo, MultiBufferSource.BufferSource, MultiTextureRenderTypeRendererProvider, boolean)`;
  - `public abstract void postRender(ElementRenderInfo, MultiBufferSource.BufferSource, MultiTextureRenderTypeRendererProvider, boolean)`;
  - `public abstract void renderElementShadow(E, boolean, float, double, double, ElementRenderInfo, GuiGraphics, MultiBufferSource.BufferSource, MultiTextureRenderTypeRendererProvider)`;
  - `public abstract boolean renderElement(E, boolean, double, float, double, double, ElementRenderInfo, GuiGraphics, MultiBufferSource.BufferSource, MultiTextureRenderTypeRendererProvider)`;
  - `public abstract boolean shouldRender(ElementRenderLocation, boolean)`.
- `xaero.map.element.render.ElementRenderProvider<E, C>` (abstrata): `begin`, `hasNext`, `getNext`, `end`.
- `xaero.map.element.render.ElementReader<E, C, R>` (abstrata): `isHidden`, `getRenderX`, `getRenderZ`,
  caixas de interação/renderização, nomes de menu/filtro, `getMenuTextFillLeftPadding`,
  `getRightClickTitleBackgroundColor`, `shouldScaleBoxWithOptionalScale`.
- `xaero.map.element.render.ElementRenderLocation.WORLD_MAP` e `getIndex()`.
- `xaero.map.element.render.ElementRenderInfo` (campos públicos como `location`, `scale`,
  `screenSizeBasedScale`, `mapDimension`).
- `xaero.map.gui.GuiMap.hiddenUI` (`public static boolean`).
- `xaero.map.entity.util.EntityUtil.getEntityX(Entity, float)` e `getEntityZ(Entity, float)`.

> Importante: `MapElementRenderHandler.add`/`ElementRenderer` são um sistema de **elementos
> posicionados no mapa** (coordenadas de mundo/dimensão), não uma API de texto fixo de HUD. Por isso
> o indicador é anexado ao marcador do jogador; não há API confirmada no World Map 1.47.0 para um
> painel fixo de informação em canto de tela.

### Dungeon Difficulty `3.8.0+1.20.1` (Forge)

- `net.dungeon_difficulty.logic.PatternMatching.getDifficultyResult(LocationData, @Nullable ResourceLocation, ScalingGoal, ServerLevel)`;
- `PatternMatching.LocationData.create(ServerLevel, BlockPos)`;
- `PatternMatching.DifficultySearchResult`: `difficulty()`, `match()`, `matchId()`;
- `LocationData.Match.scope()` (`DIMENSION`/`BIOME`/`STRUCTURE`);
- `Difficulty`: `type().name`, `level()`, `isValid()`, `typeTranslationKey()`;
- `ScalingGoal.ENTITY`.

## Build

Requisitos: JDK 17 e internet (Maven do Forge/Minecraft e Maven do Modrinth).

```bat
gradlew.bat build
```

- JAR gerado: `build/libs/dd-xaeros-worldmap-integration-1.0.0.jar`.
- Dungeon Difficulty e Xaero’s World Map são baixados do Maven do Modrinth
  (`https://api.modrinth.com/maven`) **apenas como `compileOnly`**.
- A tarefa Gradle `extractXaeroLib` extrai `META-INF/jarjar/xaerolib-forge-1.20.1-1.7.3.jar` do JAR
  do World Map para `build/xaerolib/`, usado **apenas como `compileOnly`**.
- Nenhum JAR de Minecraft, Forge, Dungeon Difficulty, Xaero’s World Map, XaeroLib ou do addon do
  Minimap é incluído, sombreado, reempacotado ou redistribuído no JAR final (o build não usa JarJar).

## Limitações

- **APIs internas e não documentadas:** o World Map 1.47.0 não publica API estável; atualizações do
  World Map/Dungeon Difficulty podem exigir ajustes. A integração só é ativada na versão exata
  `1.47.0`; em outra versão, a exibição no mapa é desativada com aviso no log (sem crash).
- **Indicador ancorado ao jogador:** a linha aparece junto ao marcador do jogador no mapa em tela
  cheia; se o mapa for arrastado para longe do jogador, o elemento sai da tela. Não existe no World
  Map 1.47.0 uma API confirmada para painel fixo de HUD.
- **Aparência:** tamanho/escala do texto acompanham `screenSizeBasedScale` do World Map; a linha é
  desenhada com fonte e sombra vanilla, sem caixa de fundo configurável.
- **Nível exibido:** `difficulty.level()` (base). `entityLevel()`/`rewardLevel()` não são exibidos;
  `per_player_difficulty` não faz parte do resultado de `PatternMatching`.
- **Consulta de área:** regras específicas de entidade não são consideradas (`sourceId == null`);
  estruturas usam o `StructureManager` do chunk + bounding box do `StructureStart` (mesma lógica do
  DD). O identificador da zona usa `DifficultySearchResult.matchId()`.
- **Avisos do DD:** os títulos/subtítulos nativos do Dungeon Difficulty não são alterados.
- **Compatibilidade:** sem Xaero’s World Map (ou com versão diferente de 1.47.0) o mod inicia e
  sincroniza normalmente, mas nada é exibido no mapa.
- **Status de verificação:** o projeto foi compilado com sucesso; **não foi executado dentro do
  Minecraft** nesta etapa. O posicionamento visual do texto em relação ao marcador deve ser validado
  em jogo seguindo os passos de teste do README de publicação (`PUBLISHING.md`).
