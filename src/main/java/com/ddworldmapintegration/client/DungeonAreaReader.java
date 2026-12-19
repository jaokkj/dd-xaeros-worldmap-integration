package com.ddworldmapintegration.client;

import net.minecraft.client.Minecraft;
import xaero.map.element.render.ElementReader;

/**
 * Posiciona cada área pelo centro real da caixa X/Z inclusiva da estrutura, respeitando a
 * conversão de dimensão do mapa. Não é interativo (não interfere na tooltip nem nos cliques).
 */
public final class DungeonAreaReader
        extends ElementReader<DungeonAreaElement, DungeonAreaContext, DungeonAreaRenderer> {

    @Override
    public boolean isHidden(DungeonAreaElement element, DungeonAreaContext context) {
        return element == null || !ClientAreaConfig.isEnabled()
                || context.dimension.isEmpty()
                || !context.dimension.equals(element.dimension());
    }

    @Override
    public double getRenderX(DungeonAreaElement element, DungeonAreaContext context, float partialTicks) {
        double centerX = (element.minX() + (double) element.maxX() + 1.0) * 0.5;
        if (!context.playerDimension.equals(element.dimension())) {
            return centerX * context.mapDimDiv;
        }
        return centerX;
    }

    @Override
    public double getRenderZ(DungeonAreaElement element, DungeonAreaContext context, float partialTicks) {
        double centerZ = (element.minZ() + (double) element.maxZ() + 1.0) * 0.5;
        if (!context.playerDimension.equals(element.dimension())) {
            return centerZ * context.mapDimDiv;
        }
        return centerZ;
    }

    @Override
    public int getInteractionBoxLeft(DungeonAreaElement element, DungeonAreaContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getInteractionBoxRight(DungeonAreaElement element, DungeonAreaContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getInteractionBoxTop(DungeonAreaElement element, DungeonAreaContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getInteractionBoxBottom(DungeonAreaElement element, DungeonAreaContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getRenderBoxLeft(DungeonAreaElement element, DungeonAreaContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getRenderBoxRight(DungeonAreaElement element, DungeonAreaContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getRenderBoxTop(DungeonAreaElement element, DungeonAreaContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getRenderBoxBottom(DungeonAreaElement element, DungeonAreaContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getLeftSideLength(DungeonAreaElement element, Minecraft mc) {
        return 0;
    }

    @Override
    public String getMenuName(DungeonAreaElement element) {
        return "";
    }

    @Override
    public String getFilterName(DungeonAreaElement element) {
        return "";
    }

    @Override
    public int getMenuTextFillLeftPadding(DungeonAreaElement element) {
        return 0;
    }

    @Override
    public int getRightClickTitleBackgroundColor(DungeonAreaElement element) {
        return 0;
    }

    @Override
    public boolean shouldScaleBoxWithOptionalScale() {
        return false;
    }

    @Override
    public boolean isOnScreen(DungeonAreaElement element, double cameraX, double cameraZ, int width, int height,
                              double scale, double screenSizeBasedScale, double rendererDimDiv,
                              DungeonAreaContext context, float partialTicks) {
        if (isHidden(element, context)) {
            return false;
        }
        int minX = element.minX();
        int maxX = element.maxX();
        int minZ = element.minZ();
        int maxZ = element.maxZ();
        if (!context.playerDimension.equals(element.dimension())) {
            minX = (int) Math.floor(minX * context.mapDimDiv);
            maxX = (int) Math.ceil(maxX * context.mapDimDiv);
            minZ = (int) Math.floor(minZ * context.mapDimDiv);
            maxZ = (int) Math.ceil(maxZ * context.mapDimDiv);
        }
        return maxX >= context.viewMinX && minX <= context.viewMaxX
                && maxZ >= context.viewMinZ && minZ <= context.viewMaxZ;
    }
}
