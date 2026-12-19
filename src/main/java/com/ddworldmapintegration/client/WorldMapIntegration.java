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
 * próprio World Map para renderizar waypoints, jogadores rastreados e claims. São registrados
 * apenas:</p>
 * <ul>
 *   <li>{@link DungeonTooltipRenderer} (tooltip sob o cursor, ordem -10);</li>
 *   <li>{@link DungeonAreaRenderer} (coloração alfa das áreas confirmadas, ordem -100).</li>
 * </ul>
 * <p>Não há indicador permanente junto ao marcador do jogador. A integração está presa à versão
 * 1.47.0 e é desativada com segurança se o World Map não estiver presente, se a versão for
 * diferente ou se qualquer erro de linkagem/registro ocorrer.</p>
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
    private static DungeonAreaRenderer areaRenderer;

    private WorldMapIntegration() {
    }

    /**
     * Idempotente: tenta registrar os renderizadores até conseguir ou até decidir desativá-los.
     * Deve ser chamado apenas no lado cliente.
     */
    public static void tryRegister() {
        if (state != State.NOT_TRIED) {
            return;
        }

        if (!ModList.get().isLoaded(XAEROWORLDMAP_MODID)) {
            state = State.DISABLED;
            DdWorldMapIntegrationMod.LOGGER.warn(
                    "Xaero's World Map não detectado; a tooltip e a coloração alfa de dificuldade no mapa "
                            + "foram desativadas (o mod continua ativo).");
            return;
        }

        String version = ModList.get().getModContainerById(XAEROWORLDMAP_MODID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("");
        if (!TARGET_VERSION.equals(version)) {
            state = State.DISABLED;
            DdWorldMapIntegrationMod.LOGGER.warn(
                    "Xaero's World Map {} detectado, mas esta integração foi feita para a versão {}; "
                            + "a tooltip e a coloração alfa de dificuldade no mapa foram desativadas.",
                    version, TARGET_VERSION);
            return;
        }

        try {
            if (WorldMap.INSTANCE == null || !WorldMap.loaded || WorldMap.mapElementRenderHandler == null) {
                return; // World Map ainda carregando (ou ainda não inicializado); tenta de novo no próximo tick
            }

            DungeonAreaRenderer newAreaRenderer = new DungeonAreaRenderer();
            DungeonTooltipRenderer newTooltipRenderer = new DungeonTooltipRenderer();
            WorldMap.mapElementRenderHandler.add(newAreaRenderer);
            WorldMap.mapElementRenderHandler.add(newTooltipRenderer);
            areaRenderer = newAreaRenderer;
            tooltipRenderer = newTooltipRenderer;
            state = State.REGISTERED;
            DdWorldMapIntegrationMod.LOGGER.info(
                    "Renderizadores de tooltip e de coloração alfa de dificuldade registrados no Xaero's World Map ({}).",
                    TARGET_VERSION);
        } catch (Throwable t) {
            state = State.DISABLED;
            DdWorldMapIntegrationMod.LOGGER.warn(
                    "Não foi possível registrar os renderizadores de dificuldade no Xaero's World Map; "
                            + "a tooltip e a coloração alfa no mapa foram desativadas.", t);
        }
    }
}
