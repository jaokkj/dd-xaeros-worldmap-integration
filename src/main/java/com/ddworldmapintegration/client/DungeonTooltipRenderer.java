package com.ddworldmapintegration.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import xaero.map.element.render.ElementRenderInfo;
import xaero.map.element.render.ElementRenderLocation;
import xaero.map.element.render.ElementRenderer;
import xaero.map.graphics.renderer.multitexture.MultiTextureRenderTypeRendererProvider;
import xaero.map.gui.GuiMap;

/**
 * Renderizador auxiliar de tooltip do World Map. Não desenha nada: captura a posição do cursor
 * ({@code ElementRenderInfo.mouseX/mouseZ/mapDimension}) e fornece um elemento invisível cujo
 * único efeito é o World Map chamar {@code ElementReader.getTooltip(...)} e desenhar a tooltip
 * nativa de hover. Ordem -10 para que waypoints/jogadores (ordem padrão 0) tenham prioridade no
 * hover e os cliques/arrasto do mapa continuem funcionando normalmente.
 */
public final class DungeonTooltipRenderer
        extends ElementRenderer<DungeonTooltipElement, DungeonTooltipContext, DungeonTooltipRenderer> {

    public DungeonTooltipRenderer() {
        super(new DungeonTooltipContext(), new DungeonTooltipProvider(), new DungeonTooltipReader());
    }

    @Override
    public int getOrder() {
        return -10;
    }

    @Override
    public boolean shouldBeDimScaled() {
        return false;
    }

    @Override
    public boolean shouldRender(ElementRenderLocation location, boolean shadow) {
        return !shadow && location != null
                && location.getIndex() == ElementRenderLocation.WORLD_MAP.getIndex();
    }

    @Override
    public void preRender(ElementRenderInfo renderInfo, MultiBufferSource.BufferSource vanillaBufferSource,
                          MultiTextureRenderTypeRendererProvider rendererProvider, boolean shadow) {
        if (renderInfo == null) {
            return;
        }
        this.context.cameraX = renderInfo.renderPos.x;
        this.context.cameraZ = renderInfo.renderPos.z;
        DungeonHoverController.onCursor(renderInfo.mouseX, renderInfo.mouseZ, renderInfo.mapDimension, GuiMap.hiddenUI);
    }

    @Override
    public void postRender(ElementRenderInfo renderInfo, MultiBufferSource.BufferSource vanillaBufferSource,
                           MultiTextureRenderTypeRendererProvider rendererProvider, boolean shadow) {
    }

    @Override
    public void renderElementShadow(DungeonTooltipElement element, boolean hovered, float optionalScale,
                                    double partialX, double partialY, ElementRenderInfo renderInfo,
                                    GuiGraphics guiGraphics, MultiBufferSource.BufferSource vanillaBufferSource,
                                    MultiTextureRenderTypeRendererProvider rendererProvider) {
    }

    @Override
    public boolean renderElement(DungeonTooltipElement element, boolean hovered, double optionalDepth,
                                 float optionalScale, double partialX, double partialY,
                                 ElementRenderInfo renderInfo, GuiGraphics guiGraphics,
                                 MultiBufferSource.BufferSource vanillaBufferSource,
                                 MultiTextureRenderTypeRendererProvider rendererProvider) {
        return false;
    }
}
