package com.ddworldmapintegration.client;

import net.minecraft.network.chat.Component;

/**
 * Retângulo de uma área de dungeon confirmada pelo servidor, em blocos X/Z inclusivos, com o
 * rótulo localizado do tipo de estrutura.
 */
public record DungeonAreaElement(String dimension, String structureId, int minX, int minZ, int maxX, int maxZ,
                                 int level, Component label) {
}
