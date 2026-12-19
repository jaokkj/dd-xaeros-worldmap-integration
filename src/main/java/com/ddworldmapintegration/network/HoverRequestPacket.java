package com.ddworldmapintegration.network;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Pacote C → S: pergunta a dificuldade de estrutura na posição (bloco X/Z) do cursor do mapa.
 */
public record HoverRequestPacket(int requestId, String dimension, int blockX, int blockZ) {
    public static final int MAX_DIMENSION_LENGTH = 256;

    public HoverRequestPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readUtf(MAX_DIMENSION_LENGTH), buf.readInt(), buf.readInt());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(requestId);
        buf.writeUtf(dimension == null ? "" : dimension, MAX_DIMENSION_LENGTH);
        buf.writeInt(blockX);
        buf.writeInt(blockZ);
    }
}
