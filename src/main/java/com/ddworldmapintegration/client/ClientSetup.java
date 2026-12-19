package com.ddworldmapintegration.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import xaero.map.gui.GuiMap;

/**
 * Registro de eventos do lado cliente. Carregado apenas quando o lado físico é o cliente.
 */
public final class ClientSetup {
    private ClientSetup() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                TickEvent.ClientTickEvent.class, ClientSetup::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                ClientPlayerNetworkEvent.LoggingOut.class, ClientSetup::onLoggingOut);
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        WorldMapIntegration.tryRegister();

        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof GuiMap) {
            DungeonHoverController.onClientTick();
            DungeonAreaController.onClientTick();
        } else {
            DungeonHoverController.onMapClosed();
            DungeonAreaController.onMapClosed();
        }
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        DungeonHoverController.onDisconnect();
        DungeonAreaController.onDisconnect();
    }
}
