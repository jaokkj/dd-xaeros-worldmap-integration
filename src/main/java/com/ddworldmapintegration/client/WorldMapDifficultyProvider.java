package com.ddworldmapintegration.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import xaero.map.element.render.ElementRenderLocation;
import xaero.map.element.render.ElementRenderProvider;
import xaero.map.gui.GuiMap;

/**
 * Fornece um único elemento (ou nenhum, quando não há dificuldade ativa ou a UI do mapa está
 * oculta) por passagem de renderização do World Map.
 */
public final class WorldMapDifficultyProvider
        extends ElementRenderProvider<WorldMapDifficultyElement, DifficultyRenderContext> {
    private WorldMapDifficultyElement next;
    private boolean served;

    @Override
    public void begin(ElementRenderLocation location, DifficultyRenderContext context) {
        next = null;
        served = false;

        if (location == null || location.getIndex() != ElementRenderLocation.WORLD_MAP.getIndex()) {
            return;
        }
        if (GuiMap.hiddenUI) {
            return;
        }

        Component line = ClientDifficultyState.getLine();
        if (line == null) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }

        next = new WorldMapDifficultyElement(player, line);
    }

    @Override
    public boolean hasNext(ElementRenderLocation location, DifficultyRenderContext context) {
        return next != null && !served;
    }

    @Override
    public WorldMapDifficultyElement getNext(ElementRenderLocation location, DifficultyRenderContext context) {
        served = true;
        WorldMapDifficultyElement element = next;
        next = null;
        return element;
    }

    @Override
    public void end(ElementRenderLocation location, DifficultyRenderContext context) {
        next = null;
    }
}
