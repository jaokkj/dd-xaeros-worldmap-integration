package com.ddworldmapintegration.client;

import net.minecraft.client.Minecraft;
import xaero.map.element.render.ElementReader;
import xaero.map.entity.util.EntityUtil;

/**
 * Posiciona o elemento nas coordenadas interpoladas do jogador local, exatamente como a seta do
 * jogador no mapa (a conversão de dimensão é aplicada pelo próprio World Map através de
 * {@code shouldBeDimScaled()}). O elemento não é interativo.
 */
public final class WorldMapDifficultyReader
        extends ElementReader<WorldMapDifficultyElement, DifficultyRenderContext, WorldMapDifficultyRenderer> {

    @Override
    public boolean isHidden(WorldMapDifficultyElement element, DifficultyRenderContext context) {
        return element == null || element.player() == null || element.line() == null
                || element.player() != Minecraft.getInstance().player;
    }

    @Override
    public double getRenderX(WorldMapDifficultyElement element, DifficultyRenderContext context, float partialTicks) {
        return EntityUtil.getEntityX(element.player(), partialTicks);
    }

    @Override
    public double getRenderZ(WorldMapDifficultyElement element, DifficultyRenderContext context, float partialTicks) {
        return EntityUtil.getEntityZ(element.player(), partialTicks);
    }

    @Override
    public int getInteractionBoxLeft(WorldMapDifficultyElement element, DifficultyRenderContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getInteractionBoxRight(WorldMapDifficultyElement element, DifficultyRenderContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getInteractionBoxTop(WorldMapDifficultyElement element, DifficultyRenderContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getInteractionBoxBottom(WorldMapDifficultyElement element, DifficultyRenderContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getRenderBoxLeft(WorldMapDifficultyElement element, DifficultyRenderContext context, float partialTicks) {
        return -180;
    }

    @Override
    public int getRenderBoxRight(WorldMapDifficultyElement element, DifficultyRenderContext context, float partialTicks) {
        return 180;
    }

    @Override
    public int getRenderBoxTop(WorldMapDifficultyElement element, DifficultyRenderContext context, float partialTicks) {
        return -48;
    }

    @Override
    public int getRenderBoxBottom(WorldMapDifficultyElement element, DifficultyRenderContext context, float partialTicks) {
        return 48;
    }

    @Override
    public int getLeftSideLength(WorldMapDifficultyElement element, Minecraft mc) {
        return 0;
    }

    @Override
    public String getMenuName(WorldMapDifficultyElement element) {
        return "";
    }

    @Override
    public String getFilterName(WorldMapDifficultyElement element) {
        return "";
    }

    @Override
    public int getMenuTextFillLeftPadding(WorldMapDifficultyElement element) {
        return 0;
    }

    @Override
    public int getRightClickTitleBackgroundColor(WorldMapDifficultyElement element) {
        return 0;
    }

    @Override
    public boolean shouldScaleBoxWithOptionalScale() {
        return false;
    }
}
