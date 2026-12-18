package com.ddworldmapintegration.client;

import com.ddworldmapintegration.network.DifficultySnapshot;

/**
 * Recebe o snapshot vindo do servidor já na thread do cliente.
 */
public final class ClientPacketHandler {
    private ClientPacketHandler() {
    }

    public static void handle(DifficultySnapshot snapshot) {
        ClientDifficultyState.update(snapshot);
    }
}
