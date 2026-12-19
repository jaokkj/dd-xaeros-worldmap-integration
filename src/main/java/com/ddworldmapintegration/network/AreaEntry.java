package com.ddworldmapintegration.network;

/**
 * Área de estrutura (dungeon) confirmada pelo servidor, enviada dentro de
 * {@link AreaSyncResponsePacket}. Coordenadas X/Z são os limites inclusivos reais da
 * {@code BoundingBox} do {@code StructureStart}.
 */
public record AreaEntry(
        String structureId,
        int minX,
        int minZ,
        int maxX,
        int maxZ,
        String typeName,
        String translationKey,
        int level,
        int remainingTtlSeconds
) {
    public static final int MAX_STRUCTURE_ID = 128;
    public static final int MAX_TYPE_NAME = 128;
    public static final int MAX_TRANSLATION_KEY = 160;
    public static final int MAX_AREAS_PER_RESPONSE = 256;
    public static final int MAX_TTL_SECONDS = 3600;
    public static final int MAX_COORD = 30_000_000;

    public AreaEntry {
        structureId = truncate(safe(structureId), MAX_STRUCTURE_ID);
        typeName = truncate(safe(typeName), MAX_TYPE_NAME);
        translationKey = truncate(safe(translationKey), MAX_TRANSLATION_KEY);
        remainingTtlSeconds = Math.max(0, Math.min(remainingTtlSeconds, MAX_TTL_SECONDS));
    }

    public boolean isValid() {
        return !structureId.isEmpty()
                && minX <= maxX && minZ <= maxZ
                && minX >= -MAX_COORD && maxX <= MAX_COORD
                && minZ >= -MAX_COORD && maxZ <= MAX_COORD
                && level > 0
                && remainingTtlSeconds > 0;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String truncate(String value, int maxChars) {
        return value.length() <= maxChars ? value : value.substring(0, maxChars);
    }
}
