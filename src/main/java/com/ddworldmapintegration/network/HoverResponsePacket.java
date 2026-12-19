package com.ddworldmapintegration.network;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Pacote S → C: resposta para {@link HoverRequestPacket}, associada ao requestId e à posição.
 */
public record HoverResponsePacket(
        int requestId,
        String dimension,
        int blockX,
        int blockZ,
        HoverTooltipResult result
) {
    public HoverResponsePacket(FriendlyByteBuf buf) {
        this(
                buf.readVarInt(),
                buf.readUtf(HoverRequestPacket.MAX_DIMENSION_LENGTH),
                buf.readInt(),
                buf.readInt(),
                readResult(buf));
    }

    private static HoverTooltipResult readResult(FriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        if (!active) {
            return HoverTooltipResult.EMPTY;
        }
        String typeName = buf.readUtf(HoverTooltipResult.MAX_TYPE_NAME);
        String translationKey = buf.readUtf(HoverTooltipResult.MAX_TRANSLATION_KEY);
        int level = buf.readVarInt();
        return HoverTooltipResult.positive(typeName, translationKey, level);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(requestId);
        buf.writeUtf(dimension == null ? "" : dimension, HoverRequestPacket.MAX_DIMENSION_LENGTH);
        buf.writeInt(blockX);
        buf.writeInt(blockZ);
        HoverTooltipResult res = result == null ? HoverTooltipResult.EMPTY : result;
        buf.writeBoolean(res.active());
        if (res.active()) {
            buf.writeUtf(res.typeName(), HoverTooltipResult.MAX_TYPE_NAME);
            buf.writeUtf(res.translationKey(), HoverTooltipResult.MAX_TRANSLATION_KEY);
            buf.writeVarInt(res.level());
        }
    }
}
