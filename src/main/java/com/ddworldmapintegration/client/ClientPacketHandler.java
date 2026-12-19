package com.ddworldmapintegration.client;

import com.ddworldmapintegration.network.AreaSyncResponsePacket;
import com.ddworldmapintegration.network.DifficultySnapshot;
import com.ddworldmapintegration.network.HoverResponsePacket;

/**
 * Recebe os pacotes S → C já na thread do cliente.
 */
public final class ClientPacketHandler {
    private ClientPacketHandler() {
    }

    /**
     * Mensagem legada do indicador permanente do jogador (id 0 do canal), mantida apenas para que o
     * registro do protocolo de rede permaneça inalterado. O indicador foi removido na 1.1.1, então
     * não há estado de UI a atualizar.
     */
    public static void handle(DifficultySnapshot snapshot) {
        // Intencionalmente vazio: o indicador junto ao marcador do jogador não existe mais.
    }

    public static void handleHoverResponse(HoverResponsePacket msg) {
        DungeonHoverController.onResponse(msg);
    }

    public static void handleAreaSyncResponse(AreaSyncResponsePacket msg) {
        DungeonAreaController.onResponse(msg);
    }
}
