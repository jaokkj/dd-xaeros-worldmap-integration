package com.ddworldmapintegration.client;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Elemento de mapa único, ancorado no jogador local, com a linha de dificuldade já formatada.
 */
public record WorldMapDifficultyElement(Player player, Component line) {
}
