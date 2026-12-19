package com.ddworldmapintegration.client;

import net.minecraft.network.chat.Component;

/**
 * Elemento auxiliar (sem desenho próprio) usado apenas para que o World Map exiba a tooltip de
 * hover quando o servidor confirmou uma dungeon sob o cursor.
 */
public record DungeonTooltipElement(String dimension, int blockX, int blockZ, Component line) {
}
