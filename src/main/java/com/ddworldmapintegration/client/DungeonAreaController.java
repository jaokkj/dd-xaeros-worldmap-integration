package com.ddworldmapintegration.client;

import com.ddworldmapintegration.network.AreaEntry;
import com.ddworldmapintegration.network.AreaSyncRequestPacket;
import com.ddworldmapintegration.network.AreaSyncResponsePacket;
import com.ddworldmapintegration.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Controla no cliente o cache e a sincronização das áreas confirmadas para a coloração alfa.
 *
 * <p>O cliente só sincroniza com o mapa aberto e a coloração ativada na configuração; envia no
 * máximo uma solicitação em andamento, respeita intervalo mínimo entre envios, mantém cache LRU
 * limitado com expiração e descarta tudo ao trocar de dimensão/mundo ou desativar a opção.</p>
 */
public final class DungeonAreaController {
    public static final int MAX_CLIENT_AREAS = 512;
    public static final long SYNC_MIN_INTERVAL_NS = 2_000_000_000L;
    public static final long SYNC_REFRESH_NS = 10_000_000_000L;
    public static final long SYNC_TIMEOUT_NS = 3_000_000_000L;
    public static final double VIEWPORT_MOVE_THRESHOLD = 64.0;
    public static final double VIEW_MARGIN_BLOCKS = 96.0;
    public static final int MAX_CLIENT_TTL_SECONDS = 600;
    public static final int MAX_COORD = AreaEntry.MAX_COORD;

    private static final LinkedHashMap<AreaKey, CachedArea> CACHE = new LinkedHashMap<>(64, 0.75f, true);

    private static boolean hasViewport = false;
    private static String viewportDimension = "";
    private static int viewMinX;
    private static int viewMinZ;
    private static int viewMaxX;
    private static int viewMaxZ;
    private static String lastViewportDimension = null;
    private static String lastPlayerDimension = null;

    private static boolean awaitingResponse = false;
    private static int inFlightRequestId = -1;
    private static String inFlightDimension = "";
    private static int inFlightMinX;
    private static int inFlightMinZ;
    private static int inFlightMaxX;
    private static int inFlightMaxZ;
    private static double inFlightCenterX;
    private static double inFlightCenterZ;
    private static long inFlightSentNs = 0L;

    private static int nextRequestId = 0;
    private static long lastSendNs = Long.MIN_VALUE;
    private static long lastSyncSuccessNs = 0L;
    private static String lastSyncedDimension = null;
    private static double lastSyncedCenterX;
    private static double lastSyncedCenterZ;

    private DungeonAreaController() {
    }

    /** Chamado pelo renderizador de áreas a cada frame enquanto a GuiMap renderiza. */
    public static void onViewport(String dimension, int minX, int minZ, int maxX, int maxZ) {
        if (dimension == null || minX > maxX || minZ > maxZ) {
            hasViewport = false;
            return;
        }
        if (lastViewportDimension != null && !lastViewportDimension.equals(dimension)) {
            clearTemporaryData();
        }
        lastViewportDimension = dimension;
        viewportDimension = dimension;
        viewMinX = minX;
        viewMinZ = minZ;
        viewMaxX = maxX;
        viewMaxZ = maxZ;
        hasViewport = true;
    }

    /** Chamado no tick do cliente somente enquanto a tela aberta é a GuiMap. */
    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            resetAll();
            return;
        }

        if (!ClientAreaConfig.isEnabled()) {
            clearTemporaryData();
            hasViewport = false;
            return;
        }

        String playerDimension = player.level().dimension().location().toString();
        if (lastPlayerDimension != null && !lastPlayerDimension.equals(playerDimension)) {
            clearTemporaryData();
        }
        lastPlayerDimension = playerDimension;

        long now = System.nanoTime();
        if (awaitingResponse && now - inFlightSentNs > SYNC_TIMEOUT_NS) {
            awaitingResponse = false;
            inFlightRequestId = -1;
            inFlightSentNs = 0L;
            lastSyncSuccessNs = 0L; // força nova tentativa respeitando o intervalo mínimo
        }

        if (!hasViewport || awaitingResponse) {
            return;
        }

        double centerX = (viewMinX + (double) viewMaxX) * 0.5;
        double centerZ = (viewMinZ + (double) viewMaxZ) * 0.5;

        boolean dimensionChanged = lastSyncedDimension == null || !lastSyncedDimension.equals(viewportDimension);
        boolean neverSynced = lastSyncSuccessNs == 0L;
        double dx = centerX - lastSyncedCenterX;
        double dz = centerZ - lastSyncedCenterZ;
        boolean moved = dimensionChanged || neverSynced
                || dx * dx + dz * dz > VIEWPORT_MOVE_THRESHOLD * VIEWPORT_MOVE_THRESHOLD;
        boolean refreshDue = !neverSynced && now - lastSyncSuccessNs >= SYNC_REFRESH_NS;
        if (!moved && !refreshDue) {
            return;
        }
        if (lastSendNs != Long.MIN_VALUE && now - lastSendNs < SYNC_MIN_INTERVAL_NS) {
            return;
        }

        int reqMinX = clampCoordinate(viewMinX);
        int reqMinZ = clampCoordinate(viewMinZ);
        int reqMaxX = clampCoordinate(viewMaxX);
        int reqMaxZ = clampCoordinate(viewMaxZ);
        if (reqMinX > reqMaxX || reqMinZ > reqMaxZ) {
            return;
        }

        int requestId = ++nextRequestId;
        awaitingResponse = true;
        inFlightRequestId = requestId;
        inFlightDimension = viewportDimension;
        inFlightMinX = reqMinX;
        inFlightMinZ = reqMinZ;
        inFlightMaxX = reqMaxX;
        inFlightMaxZ = reqMaxZ;
        inFlightCenterX = centerX;
        inFlightCenterZ = centerZ;
        inFlightSentNs = now;
        lastSendNs = now;

        NetworkHandler.sendAreaSyncRequest(viewportDimension, reqMinX, reqMinZ, reqMaxX, reqMaxZ, requestId);
    }

    /** Recebe a resposta de sincronização de áreas (já na thread do cliente). */
    public static void onResponse(AreaSyncResponsePacket msg) {
        if (msg == null) {
            return;
        }
        long now = System.nanoTime();
        if (!awaitingResponse || msg.requestId() != inFlightRequestId) {
            return; // resposta atrasada ou não solicitada
        }

        String dim = inFlightDimension;
        int reqMinX = inFlightMinX;
        int reqMinZ = inFlightMinZ;
        int reqMaxX = inFlightMaxX;
        int reqMaxZ = inFlightMaxZ;
        double reqCenterX = inFlightCenterX;
        double reqCenterZ = inFlightCenterZ;
        awaitingResponse = false;
        inFlightRequestId = -1;
        inFlightSentNs = 0L;

        if (!dim.equals(msg.dimension())
                || reqMinX != msg.minX() || reqMinZ != msg.minZ()
                || reqMaxX != msg.maxX() || reqMaxZ != msg.maxZ()) {
            return; // não corresponde à solicitação atual
        }

        Set<AreaKey> returnedKeys = new HashSet<>();
        for (AreaEntry entry : msg.areas()) {
            if (entry == null || !entry.isValid()) {
                continue;
            }
            int ttlSeconds = Math.min(entry.remainingTtlSeconds(), MAX_CLIENT_TTL_SECONDS);
            if (ttlSeconds <= 0) {
                continue;
            }
            AreaKey key = new AreaKey(dim, entry.structureId(),
                    entry.minX(), entry.minZ(), entry.maxX(), entry.maxZ());
            CachedArea area = new CachedArea(key, entry.level(), now + ttlSeconds * 1_000_000_000L);
            cachePut(key, area);
            returnedKeys.add(key);
        }

        if (!msg.truncated()) {
            Iterator<Map.Entry<AreaKey, CachedArea>> iterator = CACHE.entrySet().iterator();
            while (iterator.hasNext()) {
                AreaKey key = iterator.next().getKey();
                if (key.dimension().equals(dim)
                        && intersects(key, reqMinX, reqMinZ, reqMaxX, reqMaxZ)
                        && !returnedKeys.contains(key)) {
                    iterator.remove();
                }
            }
        }

        lastSyncSuccessNs = now;
        lastSyncedDimension = dim;
        lastSyncedCenterX = reqCenterX;
        lastSyncedCenterZ = reqCenterZ;
    }

    /** Áreas válidas (não expiradas) da dimensão que intersectam a viewport informada. */
    public static List<DungeonAreaElement> getVisibleAreas(String dimension, int minX, int minZ, int maxX, int maxZ) {
        if (!ClientAreaConfig.isEnabled() || dimension == null) {
            return List.of();
        }
        long now = System.nanoTime();
        List<DungeonAreaElement> result = new ArrayList<>();
        Iterator<Map.Entry<AreaKey, CachedArea>> iterator = CACHE.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<AreaKey, CachedArea> entry = iterator.next();
            CachedArea area = entry.getValue();
            if (now - area.expiresAtNs() >= 0L) {
                iterator.remove();
                continue;
            }
            AreaKey key = entry.getKey();
            if (!key.dimension().equals(dimension) || !intersects(key, minX, minZ, maxX, maxZ)) {
                continue;
            }
            result.add(new DungeonAreaElement(key.dimension(), key.structureId(), key.minX(), key.minZ(),
                    key.maxX(), key.maxZ(), area.level(), StructureNames.displayName(key.structureId())));
        }
        return result;
    }

    /** Chamado quando a tela do mapa em tela cheia não está mais aberta. */
    public static void onMapClosed() {
        hasViewport = false;
        awaitingResponse = false;
        inFlightRequestId = -1;
        inFlightSentNs = 0L;
    }

    /** Chamado ao desconectar. */
    public static void onDisconnect() {
        resetAll();
    }

    private static void cachePut(AreaKey key, CachedArea value) {
        CACHE.put(key, value);
        while (CACHE.size() > MAX_CLIENT_AREAS) {
            Iterator<Map.Entry<AreaKey, CachedArea>> iterator = CACHE.entrySet().iterator();
            if (!iterator.hasNext()) {
                break;
            }
            iterator.next();
            iterator.remove();
        }
    }

    private static boolean intersects(AreaKey key, int minX, int minZ, int maxX, int maxZ) {
        return key.maxX() >= minX && key.minX() <= maxX && key.maxZ() >= minZ && key.minZ() <= maxZ;
    }

    private static int clampCoordinate(int value) {
        return Math.max(-MAX_COORD, Math.min(MAX_COORD, value));
    }

    private static void clearTemporaryData() {
        CACHE.clear();
        awaitingResponse = false;
        inFlightRequestId = -1;
        inFlightSentNs = 0L;
        lastSyncSuccessNs = 0L;
        lastSyncedDimension = null;
        lastSyncedCenterX = 0.0;
        lastSyncedCenterZ = 0.0;
    }

    private static void resetAll() {
        clearTemporaryData();
        hasViewport = false;
        viewportDimension = "";
        lastViewportDimension = null;
        lastPlayerDimension = null;
        lastSendNs = Long.MIN_VALUE;
    }

    private record AreaKey(String dimension, String structureId, int minX, int minZ, int maxX, int maxZ) {
    }

    private record CachedArea(AreaKey key, int level, long expiresAtNs) {
    }
}
