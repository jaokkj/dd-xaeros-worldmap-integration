package com.ddworldmapintegration.client;

import net.minecraft.client.Minecraft;
import xaero.lib.client.gui.widget.Tooltip;
import xaero.map.element.render.ElementReader;
import xaero.map.element.render.ElementRenderLocation;

/**
 * Leitor do elemento auxiliar de tooltip. Não é clicável (right-click padrão continua igual) e
 * só reporta hover/tooltip enquanto o cursor atual estiver no bloco/dimensão confirmados.
 */
public final class DungeonTooltipReader
        extends ElementReader<DungeonTooltipElement, DungeonTooltipContext, DungeonTooltipRenderer> {

    @Override
    public boolean isHidden(DungeonTooltipElement element, DungeonTooltipContext context) {
        return !DungeonHoverController.isTooltipValid(element);
    }

    @Override
    public double getRenderX(DungeonTooltipElement element, DungeonTooltipContext context, float partialTicks) {
        return context.cameraX;
    }

    @Override
    public double getRenderZ(DungeonTooltipElement element, DungeonTooltipContext context, float partialTicks) {
        return context.cameraZ;
    }

    @Override
    public int getInteractionBoxLeft(DungeonTooltipElement element, DungeonTooltipContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getInteractionBoxRight(DungeonTooltipElement element, DungeonTooltipContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getInteractionBoxTop(DungeonTooltipElement element, DungeonTooltipContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getInteractionBoxBottom(DungeonTooltipElement element, DungeonTooltipContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getRenderBoxLeft(DungeonTooltipElement element, DungeonTooltipContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getRenderBoxRight(DungeonTooltipElement element, DungeonTooltipContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getRenderBoxTop(DungeonTooltipElement element, DungeonTooltipContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getRenderBoxBottom(DungeonTooltipElement element, DungeonTooltipContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getLeftSideLength(DungeonTooltipElement element, Minecraft mc) {
        return 0;
    }

    @Override
    public String getMenuName(DungeonTooltipElement element) {
        return "";
    }

    @Override
    public String getFilterName(DungeonTooltipElement element) {
        return "";
    }

    @Override
    public int getMenuTextFillLeftPadding(DungeonTooltipElement element) {
        return 0;
    }

    @Override
    public int getRightClickTitleBackgroundColor(DungeonTooltipElement element) {
        return 0;
    }

    @Override
    public boolean shouldScaleBoxWithOptionalScale() {
        return false;
    }

    @Override
    public boolean isInteractable(ElementRenderLocation location, DungeonTooltipElement element) {
        return location != null
                && location.getIndex() == ElementRenderLocation.WORLD_MAP.getIndex()
                && DungeonHoverController.isTooltipValid(element);
    }

    @Override
    public boolean isHoveredOnMap(ElementRenderLocation location, DungeonTooltipElement element,
                                  double mouseX, double mouseZ, double scale, double screenSizeBasedScale,
                                  double rendererDimDiv, DungeonTooltipContext context, float partialTicks) {
        // O elemento só existe para o bloco/dimensão atual do cursor (ElementRenderInfo.mouseX/Z).
        return isInteractable(location, element);
    }

    @Override
    public boolean isOnScreen(DungeonTooltipElement element, double cameraX, double cameraZ, int width, int height,
                              double scale, double screenSizeBasedScale, double rendererDimDiv,
                              DungeonTooltipContext context, float partialTicks) {
        return !isHidden(element, context);
    }

    @Override
    public boolean isRightClickValid(DungeonTooltipElement element) {
        return false;
    }

    @Override
    public Tooltip getTooltip(DungeonTooltipElement element, DungeonTooltipContext context, boolean overMenu) {
        if (isHidden(element, context)) {
            return null;
        }
        return new Tooltip(element.line());
    }
}
