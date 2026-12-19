package com.ddworldmapintegration.client;

import com.ddworldmapintegration.DdWorldMapIntegrationMod;
import net.minecraftforge.fml.ModList;
import xaero.map.WorldMap;
import xaero.map.element.MapElementRenderHandler;

/**
 * Integração com o sistema interno de elementos de mapa do Xaero's World Map 1.47.0
 * (Forge 1.20.1).
 *
 * <p>O World Map 1.47.0 não possui um sistema de "Info Display" como o do Minimap nem um pacote
 * {@code api} público. O ponto de extensão confirmado nos arquivos dessa versão é
 * {@link MapElementRenderHandler#add(xaero.map.element.render.ElementRenderer)}, utilizado pelo
 * próprio World Map para renderizar waypoints, jogadores rastreados e claims. Esta versão registra
 * apenas o renderizador auxiliar da tooltip sob o cursor; não há indicador permanente junto ao
 * marcador do jogador. A integração está presa à versão 1.47.0 e é desativada com segurança se o
 * World Map não estiver presente, se a versão for diferente ou se qualquer erro de
 * linkagem/registro ocorrer.</p>
 */
public final class WorldMapIntegration {
    public static final String XAEROWORLDMAP_MODID = "xaeroworldmap";
    public static final String TARGET_VERSION = "1.47.0";

    private enum State {
        NOT_TRIED,
        REGISTERED,
        DISABLED
    }

    private static State state = State.NOT_TRIED;
    private static DungeonTooltipRenderer tooltipRenderer;

    private WorldMapIntegration() {
    }

    /**
     * Idempotente: tenta registrar o renderizador da tooltip até conseguir ou até decidir
     * desativá-lo. Deve ser chamado apenas no lado cliente.
     */
    public static void tryRegister() {
        if (state != State.NOT_TRIED) {
            return;
        }

        if (!ModList.get().isLoaded(XAEROWORLDMAP_MODID)) {
            state = State.DISABLED;
            DdWorldMapIntegrationMod.LOGGER.warn(
                    "Xaero's World Map não detectado; a tooltip de dificuldade no mapa foi desativada "
                            + "(o mod continua ativo).");
            return;
        }

        String version = ModList.get().getModContainerById(XAEROWORLDMAP_MODID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("");
        if (!TARGET_VERSION.equals(version)) {
            state = State.DISABLED;
            DdWorldMapIntegrationMod.LOGGER.warn(
                    "Xaero's World Map {} detectado, mas esta integração foi feita para a versão {}; "
                            + "a tooltip de dificuldade no mapa foi desativada.",
                    version, TARGET_VERSION);
            return;
        }

        try {
            if (WorldMap.INSTANCE == null || !WorldMap.loaded || WorldMap.mapElementRenderHandler == null) {
                return; // World Map ainda carregando (ou ainda não inicializado); tenta de novo no próximo tick
            }

            DungeonTooltipRenderer newTooltipRenderer = new DungeonTooltipRenderer();
            WorldMap.mapElementRenderHandler.add(newTooltipRenderer);
            tooltipRenderer = newTooltipRenderer;
            state = State.REGISTERED;
            DdWorldMapIntegrationMod.LOGGER.info(
                    "Renderizador de tooltip de dificuldade registrado no Xaero's World Map ({}).",
                    TARGET_VERSION);
        } catch (Throwable t) {
            state = State.DISABLED;
            DdWorldMapIntegrationMod.LOGGER.warn(
                    "Não foi possível registrar a tooltip de dificuldade no Xaero's World Map; "
                            + "a tooltip de dificuldade no mapa foi desativada.", t);
        }
    }
}
