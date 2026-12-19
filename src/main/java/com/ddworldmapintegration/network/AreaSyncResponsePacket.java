package com.ddworldmapintegration.network;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pacote S → C: lista limitada de áreas de dungeon confirmadas que intersectam a região pedida.
 */
public record AreaSyncResponsePacket(
        int requestId,
        String dimension,
        int minX,
        int minZ,
        int maxX,
        int maxZ,
        List<AreaEntry> areas,
        boolean truncated
) {
    public AreaSyncResponsePacket {
        dimension = dimension == null ? "" : dimension;
        areas = areas == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(areas));
    }

    public AreaSyncResponsePacket(FriendlyByteBuf buf) {
        this(
                buf.readVarInt(),
                buf.readUtf(AreaSyncRequestPacket.MAX_DIMENSION_LENGTH),
                buf.readInt(),
                buf.readInt(),
                buf.readInt(),
                buf.readInt(),
                readAreas(buf),
                buf.readBoolean());
    }

    private static List<AreaEntry> readAreas(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        if (count < 0 || count > AreaEntry.MAX_AREAS_PER_RESPONSE) {
            throw new IllegalArgumentException("Invalid area count: " + count);
        }
        List<AreaEntry> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String structureId = buf.readUtf(AreaEntry.MAX_STRUCTURE_ID);
            int minX = buf.readInt();
            int minZ = buf.readInt();
            int maxX = buf.readInt();
            int maxZ = buf.readInt();
            String typeName = buf.readUtf(AreaEntry.MAX_TYPE_NAME);
            String translationKey = buf.readUtf(AreaEntry.MAX_TRANSLATION_KEY);
            int level = buf.readVarInt();
            int remainingTtlSeconds = buf.readVarInt();
            list.add(new AreaEntry(structureId, minX, minZ, maxX, maxZ, typeName, translationKey, level,
                    remainingTtlSeconds));
        }
        return list;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(requestId);
        buf.writeUtf(dimension, AreaSyncRequestPacket.MAX_DIMENSION_LENGTH);
        buf.writeInt(minX);
        buf.writeInt(minZ);
        buf.writeInt(maxX);
        buf.writeInt(maxZ);
        int count = Math.min(areas.size(), AreaEntry.MAX_AREAS_PER_RESPONSE);
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            AreaEntry entry = areas.get(i);
            buf.writeUtf(entry.structureId(), AreaEntry.MAX_STRUCTURE_ID);
            buf.writeInt(entry.minX());
            buf.writeInt(entry.minZ());
            buf.writeInt(entry.maxX());
            buf.writeInt(entry.maxZ());
            buf.writeUtf(entry.typeName(), AreaEntry.MAX_TYPE_NAME);
            buf.writeUtf(entry.translationKey(), AreaEntry.MAX_TRANSLATION_KEY);
            buf.writeVarInt(entry.level());
            buf.writeVarInt(entry.remainingTtlSeconds());
        }
        buf.writeBoolean(truncated);
    }
}
