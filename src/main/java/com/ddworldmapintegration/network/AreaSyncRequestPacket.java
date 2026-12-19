package com.ddworldmapintegration.network;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Pacote C → S: solicita as áreas de dungeon confirmadas que intersectam a região visível do mapa
 * (blocos X/Z, inclusivo) na dimensão visualizada.
 */
public record AreaSyncRequestPacket(
        int requestId,
        String dimension,
        int minX,
        int minZ,
        int maxX,
        int maxZ
) {
    public static final int MAX_DIMENSION_LENGTH = 256;

    public AreaSyncRequestPacket(FriendlyByteBuf buf) {
        this(
                buf.readVarInt(),
                buf.readUtf(MAX_DIMENSION_LENGTH),
                buf.readInt(),
                buf.readInt(),
                buf.readInt(),
                buf.readInt());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(requestId);
        buf.writeUtf(dimension == null ? "" : dimension, MAX_DIMENSION_LENGTH);
        buf.writeInt(minX);
        buf.writeInt(minZ);
        buf.writeInt(maxX);
        buf.writeInt(maxZ);
    }
}
