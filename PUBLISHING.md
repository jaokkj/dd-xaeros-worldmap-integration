# Metadados de publicação — DD & Xaero’s World Map Integration

Use estas informações ao publicar o mod (Modrinth, CurseForge, GitHub Releases ou distribuição
própria). O projeto ainda não foi publicado.

## Identificação

| Campo | Valor |
|---|---|
| Nome | DD & Xaero’s World Map Integration |
| Nome técnico / arquivo | `ddworldmapintegration` / `dd-xaeros-worldmap-integration-1.2.0.jar` |
| Mod ID | `ddworldmapintegration` |
| Versão | `1.2.0` |
| Autor | wxsilv4 |
| Licença | MIT — Copyright (c) 2026 wxsilv4 |
| Tipo de projeto | Addon de integração (cliente + servidor) |
| Loader / jogo | Forge 47.x — Minecraft 1.20.1 — Java 17 |
| Protocolo de rede | v3 (cliente e servidor devem usar o mod 1.2.0) |
| Projeto relacionado | `DD & Xaero’s Minimap Integration` (`ddminimaphud`) — opcional, não é dependência |

## Descrição curta

- **pt-BR:** Integra o Dungeon Difficulty ao Xaero’s World Map com tooltip sob o cursor e coloração
  translúcida opcional das áreas reais de dungeon confirmadas pelo servidor, com nome localizado da
  estrutura no centro da área. Configuração pela tela do Forge na lista de mods (ativa/desativa e
  opacidade de 5% a 35%, aplicada imediatamente ao salvar). Sem indicador permanente no marcador do
  jogador.
- **en-US:** Integrates Dungeon Difficulty with Xaero’s World Map with a cursor hover tooltip and
  optional translucent coloring of server-confirmed dungeon areas, with the localized structure name
  centered in the area. Configured through the Forge mod list config screen (enable/disable and
  5%–35% opacity, applied immediately on save). No permanent indicator at the player marker.

## Dependências para publicação

| Dependência | Versão | Obrigatória | Lado | Observação |
|---|---|---|---|---|
| Forge | `47.x` (`[47,)`) | sim | ambos | compilado contra 47.2.0; usa `ConfigScreenHandler.ConfigScreenFactory` nativo |
| Minecraft | `1.20.1` (`[1.20.1,1.21)`) | sim | ambos | |
| Dungeon Difficulty | `3.8.0+1.20.1` (`[3.8.0,3.9.0)`) | sim | ambos | tooltip e confirmação das áreas no servidor lógico |
| Xaero’s World Map | `1.47.0` Forge 1.20.1 | opcional | cliente | integração validada só nessa versão; sem ele/outra versão, tooltip/coloração/rótulo são desativados com aviso no log |
| XaeroLib | `1.7.3` | não declarar | cliente | já vem embutido no JAR do Xaero’s World Map via JarJar; usado só como `compileOnly` no build |
| Xaero’s Minimap / `ddminimaphud` | — | não | — | não são necessários |
| Biblioteca externa de config | — | não | — | a tela usa apenas o mecanismo do Forge 47.2.0 |

## Instalação (texto para a página de publicação)

1. Instale o Forge 47.x para Minecraft 1.20.1 (Java 17).
2. Coloque `dd-xaeros-worldmap-integration-1.2.0.jar` e `Dungeon Difficulty 3.8.0+1.20.1` na pasta
   `mods/` do servidor (se houver) e de cada cliente. Cliente e servidor devem usar o mod `1.2.0`
   (protocolo v3).
3. Nos clientes, instale também o `Xaero’s World Map 1.47.0` para Forge 1.20.1. O Xaero’s Minimap
   não é necessário.
4. Abra o mapa em tela cheia do Xaero’s World Map e passe o mouse sobre uma dungeon reconhecida pelo
   Dungeon Difficulty (com o chunk correspondente já carregado no servidor): a tooltip nativa do
   mapa mostra o tipo e o nível.
5. Para colorir as áreas e exibir o nome da estrutura no centro, abra **Mods → DD & Xaero's World
   Map Integration → Config**, ative **Coloração das dungeons** e ajuste a **Opacidade** (5%–35%);
   clique em **Salvar** (aplica imediatamente, sem reiniciar). A configuração também fica em
   `config/ddworldmapintegration-client.toml` (`enabled = false` e `opacity = 0.15` por padrão).

## Configuração no jogo e arquivo

- Tela acessível pela lista de mods do Forge (`ConfigScreenHandler.ConfigScreenFactory`):
  - `Coloração das dungeons: Ligada/Desligada` (`enabled`, padrão `false`);
  - `Opacidade` (`opacity`, 5%–35%, padrão 15%);
  - `Salvar` aplica e grava imediatamente; `Cancelar`/`ESC` descarta.
- Textos da tela em `pt_br` e `en_us`.
- Escala de cores por nível: 1 verde, 2 amarelo, 3 laranja, 4 vermelho, 5 magenta, ≥6 violeta/azul.
- Rótulo central: nome do tipo de estrutura (não é nome de instância). Verifica
  `structure.<namespace>.<path>` se existir (`I18n.exists`; o vanilla 1.20.1 não traz essas chaves);
  caso contrário usa fallback legível do identificador registrado
  (`minecraft:simple_dungeon` → `Simple Dungeon`). Oculto se a área for pequena demais no zoom
  atual; a área não é ampliada para caber o texto.

## Novidades da 1.2.0

- Tela de configuração dentro do jogo pela lista de mods do Forge, sem dependência externa, com
  textos em `pt_br`/`en_us` e aplicação imediata ao salvar.
- Nome localizado do tipo de estrutura desenhado no centro de cada área colorida, com sombra e
  ocultação automática em áreas pequenas; nada é desenhado quando a coloração está desligada.
- Preservados: tooltip sob o cursor, detecção por `BoundingBox` real, índice/sincronização/cache e
  limites da versão alfa `1.2.0-alpha.1`, remoção do indicador permanente e ausência de highlighters
  do Xaero.
- Os JARs `1.0.0`, `1.1.0`, `1.1.1` e `1.2.0-alpha.1` não são sobrescritos.

## Passos sugeridos para teste em jogo (ainda não executados)

1. Iniciar um mundo singleplayer ou servidor dedicado 1.20.1 Forge 47.2.0 com Dungeon Difficulty
   3.8.0+1.20.1 e o JAR 1.2.0; no cliente, com Xaero’s World Map 1.47.0.
2. Confirmar no log o registro dos renderizadores de tooltip e de coloração no World Map (`1.47.0`).
3. Abrir **Mods → DD & Xaero's World Map Integration → Config** e testar textos em `pt_br`/`en_us`,
   alternância Ligada/Desligada, slider de 5% a 35%, **Salvar** (aplicação imediata e persistência
   no TOML após reiniciar) e **Cancelar/ESC**.
4. Confirmar os padrões (`enabled=false`, `opacity=0.15`): sem coloração, sem rótulo e tooltip
   funcionando.
5. Ativar a coloração e testar `opacity = 0.05`, `0.15` e `0.35`; confirmar que a cor cobre
   exatamente a caixa real da estrutura (até o último bloco), sem pintar o chunk inteiro.
6. Testar zoom, arrasto, troca de dimensão visualizada, projeção Nether/Overworld e dimensões
   customizadas; confirmar que a sobreposição e o rótulo acompanham posição, escala e dimensão.
7. Verificar o rótulo centralizado (`minecraft:simple_dungeon` → `Simple Dungeon`), com sombra,
   abaixo de waypoints/jogadores/setas/textos/tooltip; afastar o zoom até o rótulo sumir em áreas
   pequenas e confirmar que a área colorida não é ampliada; testar `structure.<namespace>.<path>` via
   resource pack.
8. Confirmar a escala de cores por nível e estruturas sobrepostas.
9. Fechar/reabrir o mapa, trocar de dimensão, desativar a coloração, fazer logout/login e confirmar
   limpeza de cache/pendências; afastar para chunks descarregados e confirmar ausência de
   cores/rótulos/tooltips incorretas e de carregamento de chunks.
10. Medir FPS, memória e tráfego com muitas áreas no índice; confirmar no máximo 1 solicitação de
    áreas a cada 2 s por cliente e 2/s por jogador no servidor.

## Checklist antes de publicar

- [ ] `./gradlew build` sem erros e JAR em `build/libs/dd-xaeros-worldmap-integration-1.2.0.jar`
      (sem sobrescrever `1.0.0`, `1.1.0`, `1.1.1` e `1.2.0-alpha.1`).
- [ ] Conferir que o JAR não contém classes de terceiros (Dungeon Difficulty, Xaero’s World Map,
      XaeroLib, Minecraft/Forge, `ddminimaphud`).
- [ ] Validar os passos de teste em jogo acima (esta versão foi apenas compilada, não executada no
      Minecraft).
- [ ] Anexar `LICENSE` (MIT, 2026 wxsilv4) na página de publicação e no repositório.
