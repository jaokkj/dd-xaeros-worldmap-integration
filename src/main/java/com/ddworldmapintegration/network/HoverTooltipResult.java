package com.ddworldmapintegration.network;

/**
 * Resultado de uma consulta de tooltip sob o cursor.
 *
 * <p>{@code active == false} representa resultado negativo (fora de estrutura reconhecida pelo
 * Dungeon Difficulty, sem dificuldade válida, chunk não carregado ou solicitação rejeitada).</p>
 */
public record HoverTooltipResult(boolean active, String typeName, String translationKey, int level) {
    public static final int MAX_TYPE_NAME = 128;
    public static final int MAX_TRANSLATION_KEY = 160;
    public static final HoverTooltipResult EMPTY = new HoverTooltipResult(false, "", "", 0);

    public HoverTooltipResult {
        typeName = safe(typeName);
        translationKey = safe(translationKey);
        if (!active) {
            typeName = "";
            translationKey = "";
            level = 0;
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    public static HoverTooltipResult positive(String typeName, String translationKey, int level) {
        return new HoverTooltipResult(true, typeName, translationKey, level);
    }
}
