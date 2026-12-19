package com.ddworldmapintegration.client;

import xaero.map.element.render.ElementRenderLocation;
import xaero.map.element.render.ElementRenderProvider;

import java.util.List;

/**
 * Fornece as áreas confirmadas que intersectam a viewport atual do mapa (somente quando a
 * coloração está ativada nas configurações do cliente).
 */
public final class DungeonAreaProvider extends ElementRenderProvider<DungeonAreaElement, DungeonAreaContext> {
    private List<DungeonAreaElement> areas = List.of();
    private int index = 0;

    @Override
    public void begin(ElementRenderLocation location, DungeonAreaContext context) {
        areas = List.of();
        index = 0;
        if (location == null || location.getIndex() != ElementRenderLocation.WORLD_MAP.getIndex()) {
            return;
        }
        if (!ClientAreaConfig.isEnabled() || context.dimension.isEmpty()) {
            return;
        }
        areas = DungeonAreaController.getVisibleAreas(context.dimension,
                context.viewMinX, context.viewMinZ, context.viewMaxX, context.viewMaxZ);
    }

    @Override
    public boolean hasNext(ElementRenderLocation location, DungeonAreaContext context) {
        return index < areas.size();
    }

    @Override
    public DungeonAreaElement getNext(ElementRenderLocation location, DungeonAreaContext context) {
        return areas.get(index++);
    }

    @Override
    public void end(ElementRenderLocation location, DungeonAreaContext context) {
        areas = List.of();
        index = 0;
    }
}
