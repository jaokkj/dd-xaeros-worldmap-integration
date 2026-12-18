package com.ddworldmapintegration.client;

import com.ddworldmapintegration.DdWorldMapIntegrationMod;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import xaero.map.element.render.ElementRenderInfo;
import xaero.map.element.render.ElementRenderLocation;
import xaero.map.element.render.ElementRenderer;
import xaero.map.graphics.renderer.multitexture.MultiTextureRenderTypeRendererProvider;

/**
 * Renderiza a linha de dificuldade como um elemento de mapa do Xaero's World Map, logo abaixo do
 * marcador do jogador. Usa apenas o contrato público de {@link ElementRenderer} confirmado no
 * Xaero's World Map 1.47.0.
 */
public final class WorldMapDifficultyRenderer
        extends ElementRenderer<WorldMapDifficultyElement, DifficultyRenderContext, WorldMapDifficultyRenderer> {
    private static final float TEXT_SCALE = 1.5f;
    private static final float VERTICAL_OFFSET = 9.0f;
    private static final int TEXT_COLOR = 0xFFFFFFFF;

    private static volatile boolean failureLogged = false;

    public WorldMapDifficultyRenderer() {
        super(new DifficultyRenderContext(), new WorldMapDifficultyProvider(), new WorldMapDifficultyReader());
    }

    /** Desenha depois dos renderizadores padrão (waypoints, jogadores, claims usam ordem 0). */
    @Override
    public int getOrder() {
        return 1000;
    }

    /** Mesma conversão de dimensão aplicada à seta do jogador pelo World Map. */
    @Override
    public boolean shouldBeDimScaled() {
        return true;
    }

    @Override
    public boolean shouldRender(ElementRenderLocation location, boolean shadow) {
        return !shadow && location != null
                && location.getIndex() == ElementRenderLocation.WORLD_MAP.getIndex();
    }

    @Override
    public void preRender(ElementRenderInfo renderInfo, MultiBufferSource.BufferSource vanillaBufferSource,
                          MultiTextureRenderTypeRendererProvider rendererProvider, boolean shadow) {
    }

    @Override
    public void postRender(ElementRenderInfo renderInfo, MultiBufferSource.BufferSource vanillaBufferSource,
                           MultiTextureRenderTypeRendererProvider rendererProvider, boolean shadow) {
    }

    @Override
    public void renderElementShadow(WorldMapDifficultyElement element, boolean hovered, float optionalScale,
                                    double partialX, double partialY, ElementRenderInfo renderInfo,
                                    GuiGraphics guiGraphics, MultiBufferSource.BufferSource vanillaBufferSource,
                                    MultiTextureRenderTypeRendererProvider rendererProvider) {
    }

    @Override
    public boolean renderElement(WorldMapDifficultyElement element, boolean hovered, double optionalDepth,
                                 float optionalScale, double partialX, double partialY,
                                 ElementRenderInfo renderInfo, GuiGraphics guiGraphics,
                                 MultiBufferSource.BufferSource vanillaBufferSource,
                                 MultiTextureRenderTypeRendererProvider rendererProvider) {
        Component line = element.line();
        if (line == null) {
            return false;
        }

        try {
            Minecraft mc = Minecraft.getInstance();
            Font font = mc.font;
            int textWidth = font.width(line);

            float pixelScale = optionalScale > 0.0f ? optionalScale : 1.0f;
            float textScale = pixelScale * TEXT_SCALE;

            PoseStack pose = guiGraphics.pose();
            pose.pushPose();
            pose.translate(partialX, partialY, 0.0);
            pose.translate(0.0, VERTICAL_OFFSET * pixelScale, 0.0);
            pose.scale(textScale, textScale, 1.0f);

            Matrix4f matrix = pose.last().pose();
            font.drawInBatch(line, -textWidth / 2.0f, 0.0f, TEXT_COLOR, true, matrix, vanillaBufferSource,
                    Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            pose.popPose();
        } catch (Throwable t) {
            if (!failureLogged) {
                failureLogged = true;
                DdWorldMapIntegrationMod.LOGGER.warn(
                        "Falha ao renderizar a dificuldade no Xaero's World Map; o elemento será omitido.", t);
            }
        }
        return false;
    }
}
