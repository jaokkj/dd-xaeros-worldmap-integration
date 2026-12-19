package com.ddworldmapintegration.server;

import com.ddworldmapintegration.DdWorldMapIntegrationMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Eventos do servidor lógico relacionados à tooltip sob o cursor (limpeza de estado por jogador e
 * no desligamento do servidor). O antigo indicador permanente junto ao marcador do jogador foi
 * removido na 1.1.1.
 */
@Mod.EventBusSubscriber(modid = DdWorldMapIntegrationMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ServerEvents {
    private ServerEvents() {
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerHoverService.removePlayer(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ServerHoverService.reset();
    }
}
