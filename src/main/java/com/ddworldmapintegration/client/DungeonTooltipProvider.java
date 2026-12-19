package com.ddworldmapintegration.client;

import xaero.map.element.render.ElementRenderLocation;
import xaero.map.element.render.ElementRenderProvider;

/**
 * Fornece no máximo um elemento auxiliar de tooltip por frame, somente quando há resultado
 * positivo confirmado pelo servidor para o bloco/dimensão atual do cursor.
 */
public final class DungeonTooltipProvider
        extends ElementRenderProvider<DungeonTooltipElement, DungeonTooltipContext> {
    private DungeonTooltipElement next;
    private boolean served;

    @Override
    public void begin(ElementRenderLocation location, DungeonTooltipContext context) {
        next = null;
        served = false;
        if (location == null || location.getIndex() != ElementRenderLocation.WORLD_MAP.getIndex()) {
            return;
        }
        next = DungeonHoverController.getActiveTooltip();
    }

    @Override
    public boolean hasNext(ElementRenderLocation location, DungeonTooltipContext context) {
        return next != null && !served;
    }

    @Override
    public DungeonTooltipElement getNext(ElementRenderLocation location, DungeonTooltipContext context) {
        served = true;
        DungeonTooltipElement element = next;
        next = null;
        return element;
    }

    @Override
    public void end(ElementRenderLocation location, DungeonTooltipContext context) {
        next = null;
    }
}
