package com.ddworldmapintegration.client;

import com.ddworldmapintegration.DdWorldMapIntegrationMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import xaero.map.element.render.ElementRenderInfo;
import xaero.map.element.render.ElementRenderLocation;
import xaero.map.element.render.ElementRenderer;
import xaero.map.graphics.CustomRenderTypes;
import xaero.map.graphics.renderer.multitexture.MultiTextureRenderTypeRendererProvider;

/**
 * Sobreposição translúcida alfa das áreas confirmadas de dungeon.
 *
 * <p>Usa o mesmo passa de renderização dos elementos de mapa do World Map
 * ({@code MapElementRenderHandler}), com ordem -100: é desenhada depois dos tiles do mapa e antes
 * de waypoints, jogadores, seta do jogador, textos e botões (ordens 0/1000 e UI posterior), sem
 * encobrir ícones, marcadores ou textos. A pose já contém zoom, escala, posição e conversão de
 * dimensão do mapa; aqui só se aplica o deslocamento fracionário do elemento e o tamanho real da
 * caixa da estrutura multiplicado por {@code renderInfo.scale}.</p>
 */
public final class DungeonAreaRenderer
        extends ElementRenderer<DungeonAreaElement, DungeonAreaContext, DungeonAreaRenderer> {
    private static final float LABEL_SCALE = 1.25f;
    private static final float LABEL_PADDING = 4.0f;
    private static final int LABEL_COLOR = 0xFFFFFFFF;
    private static volatile boolean failureLogged = false;

    public DungeonAreaRenderer() {
        super(new DungeonAreaContext(), new DungeonAreaProvider(), new DungeonAreaReader());
    }

    @Override
    public int getOrder() {
        return -100; // abaixo de waypoints/jogadores/claims (0) e da tooltip (-10)
    }

    @Override
    public boolean shouldBeDimScaled() {
        return true;
    }

    @Override
    public boolean shouldRender(ElementRenderLocation location, boolean shadow) {
        return !shadow && location != null
                && location.getIndex() == ElementRenderLocation.WORLD_MAP.getIndex()
                && ClientAreaConfig.isEnabled();
    }

    @Override
    public void preRender(ElementRenderInfo renderInfo, MultiBufferSource.BufferSource vanillaBufferSource,
                          MultiTextureRenderTypeRendererProvider rendererProvider, boolean shadow) {
        if (renderInfo == null || renderInfo.mapDimension == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        this.context.dimension = renderInfo.mapDimension.location().toString();
        LocalPlayer player = mc.player;
        this.context.playerDimension = player == null
                ? ""
                : player.level().dimension().location().toString();
        this.context.mapDimDiv = computeDimensionDivisor(renderInfo);

        double scale = renderInfo.scale > 1.0E-6 ? renderInfo.scale : 1.0E-6;
        double halfWidth = (mc.getWindow().getWidth() / 2.0) / scale;
        double halfHeight = (mc.getWindow().getHeight() / 2.0) / scale;
        double margin = DungeonAreaController.VIEW_MARGIN_BLOCKS;
        double cameraX = renderInfo.renderPos.x;
        double cameraZ = renderInfo.renderPos.z;

        this.context.viewMinX = floorClamped(cameraX - halfWidth - margin);
        this.context.viewMaxX = floorClamped(cameraX + halfWidth + margin);
        this.context.viewMinZ = floorClamped(cameraZ - halfHeight - margin);
        this.context.viewMaxZ = floorClamped(cameraZ + halfHeight + margin);

        DungeonAreaController.onViewport(this.context.dimension,
                this.context.viewMinX, this.context.viewMinZ, this.context.viewMaxX, this.context.viewMaxZ);
    }

    @Override
    public void postRender(ElementRenderInfo renderInfo, MultiBufferSource.BufferSource vanillaBufferSource,
                           MultiTextureRenderTypeRendererProvider rendererProvider, boolean shadow) {
        if (!shadow && vanillaBufferSource != null) {
            vanillaBufferSource.endBatch();
        }
    }

    @Override
    public void renderElementShadow(DungeonAreaElement element, boolean hovered, float optionalScale,
                                    double partialX, double partialY, ElementRenderInfo renderInfo,
                                    GuiGraphics guiGraphics, MultiBufferSource.BufferSource vanillaBufferSource,
                                    MultiTextureRenderTypeRendererProvider rendererProvider) {
    }

    @Override
    public boolean renderElement(DungeonAreaElement element, boolean hovered, double optionalDepth,
                                 float optionalScale, double partialX, double partialY,
                                 ElementRenderInfo renderInfo, GuiGraphics guiGraphics,
                                 MultiBufferSource.BufferSource vanillaBufferSource,
                                 MultiTextureRenderTypeRendererProvider rendererProvider) {
        if (!ClientAreaConfig.isEnabled() || renderInfo == null || guiGraphics == null || vanillaBufferSource == null) {
            return false;
        }
        try {
            float opacity = (float) ClientAreaConfig.getOpacity();
            int rgb = AreaColorScale.rgbForLevel(element.level());
            float red = ((rgb >> 16) & 0xFF) / 255.0f;
            float green = ((rgb >> 8) & 0xFF) / 255.0f;
            float blue = (rgb & 0xFF) / 255.0f;

            double scale = renderInfo.scale;
            double areaWidth = (element.maxX() - element.minX() + 1) * scale;
            double areaHeight = (element.maxZ() - element.minZ() + 1) * scale;
            float halfWidth = (float) (areaWidth * 0.5);
            float halfHeight = (float) (areaHeight * 0.5);
            if (halfWidth <= 0.0f || halfHeight <= 0.0f) {
                return false;
            }

            PoseStack pose = guiGraphics.pose();
            pose.pushPose();
            pose.translate(partialX, partialY, 0.0);
            Matrix4f matrix = pose.last().pose();
            VertexConsumer consumer = vanillaBufferSource.getBuffer(CustomRenderTypes.MAP_COLOR_OVERLAY);
            fillQuad(consumer, matrix, -halfWidth, -halfHeight, halfWidth, halfHeight, red, green, blue, opacity);

            drawCenteredLabel(element, optionalScale, areaWidth, areaHeight, pose, vanillaBufferSource, guiGraphics);
            pose.popPose();
        } catch (Throwable t) {
            if (!failureLogged) {
                failureLogged = true;
                DdWorldMapIntegrationMod.LOGGER.warn(
                        "Falha ao renderizar a coloração alfa das áreas de dungeon no Xaero's World Map.", t);
            }
        }
        return false;
    }

    /**
     * Desenha o nome localizado do tipo de estrutura centralizado nos limites reais da área.
     * O texto não é ampliado para caber: se a área (na escala/zoom atual) não comportar o rótulo
     * com uma pequena margem, o nome é omitido. Usa sombra para contraste e é desenhado na mesma
     * ordem -100 (abaixo de waypoints, jogadores, seta, textos e tooltip).
     */
    private static void drawCenteredLabel(DungeonAreaElement element, float optionalScale,
                                          double areaWidth, double areaHeight, PoseStack pose,
                                          MultiBufferSource.BufferSource vanillaBufferSource,
                                          GuiGraphics guiGraphics) {
        Component label = element.label();
        if (label == null || label.getString().isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int textWidth = font.width(label);
        if (textWidth <= 0) {
            return;
        }

        float pixelScale = optionalScale > 0.0f ? optionalScale : 1.0f;
        float textScale = pixelScale * LABEL_SCALE;
        float localLabelWidth = textWidth * textScale;
        float localLabelHeight = font.lineHeight * textScale;
        float padding = LABEL_PADDING * pixelScale;
        if (localLabelWidth + padding * 2.0f > areaWidth || localLabelHeight + padding * 2.0f > areaHeight) {
            return; // área pequena demais para o nome ficar legível
        }

        pose.pushPose();
        pose.scale(textScale, textScale, 1.0f);
        Matrix4f textMatrix = pose.last().pose();
        font.drawInBatch(label, -textWidth / 2.0f, -font.lineHeight / 2.0f, LABEL_COLOR, true, textMatrix,
                vanillaBufferSource, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private static double computeDimensionDivisor(ElementRenderInfo renderInfo) {
        double viewedScale = renderInfo.backgroundCoordinateScale;
        double playerScale = renderInfo.renderEntityDimensionScale;
        if (!Double.isFinite(viewedScale) || !Double.isFinite(playerScale) || playerScale == 0.0) {
            return 1.0;
        }
        return viewedScale / playerScale;
    }

    private static int floorClamped(double value) {
        double floored = Math.floor(value);
        if (floored < -DungeonAreaController.MAX_COORD) {
            return -DungeonAreaController.MAX_COORD;
        }
        if (floored > DungeonAreaController.MAX_COORD) {
            return DungeonAreaController.MAX_COORD;
        }
        return (int) floored;
    }

    private static void fillQuad(VertexConsumer consumer, Matrix4f matrix,
                                 float x1, float y1, float x2, float y2,
                                 float red, float green, float blue, float alpha) {
        consumer.vertex(matrix, x1, y2, 0.0f).color(red, green, blue, alpha).endVertex();
        consumer.vertex(matrix, x2, y2, 0.0f).color(red, green, blue, alpha).endVertex();
        consumer.vertex(matrix, x2, y1, 0.0f).color(red, green, blue, alpha).endVertex();
        consumer.vertex(matrix, x1, y1, 0.0f).color(red, green, blue, alpha).endVertex();
    }
}
