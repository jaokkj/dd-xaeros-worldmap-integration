package com.ddworldmapintegration.client;

import com.ddworldmapintegration.network.HoverResponsePacket;
import com.ddworldmapintegration.network.HoverTooltipResult;
import com.ddworldmapintegration.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controla a tooltip de dificuldade sob o cursor do Xaero's World Map: posição atual, cache
 * limitado, limite de solicitações, no máximo uma consulta em andamento e descarte de respostas
 * atrasadas.
 *
 * <p>Tudo roda na thread do cliente. O cliente não faz nenhuma consulta ao Dungeon Difficulty;
 * apenas pergunta ao servidor pela posição (bloco X/Z) e dimensão do cursor, no máximo 4 vezes por
 * segundo e com intervalo mínimo de 250 ms entre envios.</p>
 */
public final class DungeonHoverController {
    public static final int MAX_REQUESTS_PER_SECOND = 4;
    public static final long MIN_SEND_INTERVAL_NS = 250_000_000L;
    public static final long RATE_WINDOW_NS = 1_000_000_000L;
    public static final long RESPONSE_TIMEOUT_NS = 3_000_000_000L;
    public static final long CACHE_TTL_NS = 10_000_000_000L;
    public static final int CACHE_MAX_ENTRIES = 64;
    public static final int MAX_COORD = 30_000_000;

    private static final LinkedHashMap<PosKey, CachedHover> CACHE = new LinkedHashMap<>(32, 0.75f, true);
    private static final ArrayDeque<Long> SEND_TIMES = new ArrayDeque<>();

    private static boolean hasCursor = false;
    private static String cursorDimension = "";
    private static int cursorBlockX;
    private static int cursorBlockZ;
    private static String lastMapDimension = null;
    private static String lastPlayerDimension = null;

    private static boolean awaitingResponse = false;
    private static int inFlightRequestId = -1;
    private static PosKey inFlightKey = null;
    private static long inFlightSentNs = 0L;
    private static int nextRequestId = 0;
    private static long lastSendNs = Long.MIN_VALUE;

    private DungeonHoverController() {
    }

    /**
     * Chamado pelo renderizador do World Map a cada frame enquanto o mapa em tela cheia está
     * aberto, com a posição do mundo sob o cursor fornecida por {@code ElementRenderInfo}.
     */
    public static void onCursor(double mouseX, double mouseZ, ResourceKey<Level> mapDimension, boolean hiddenUI) {
        if (mapDimension == null || hiddenUI || !Double.isFinite(mouseX) || !Double.isFinite(mouseZ)) {
            hasCursor = false;
            return;
        }

        double flooredX = Math.floor(mouseX);
        double flooredZ = Math.floor(mouseZ);
        if (flooredX < -MAX_COORD || flooredX > MAX_COORD || flooredZ < -MAX_COORD || flooredZ > MAX_COORD) {
            hasCursor = false;
            return;
        }

        int blockX = (int) flooredX;
        int blockZ = (int) flooredZ;
        String dimension = mapDimension.location().toString();

        if (lastMapDimension != null && !lastMapDimension.equals(dimension)) {
            // Dimensão visualizada mudou: descarta tooltip, pendência, consulta em andamento e cache.
            clearHoverData();
        }
        lastMapDimension = dimension;

        if (hasCursor && blockX == cursorBlockX && blockZ == cursorBlockZ && dimension.equals(cursorDimension)) {
            return; // posição repetida
        }

        cursorDimension = dimension;
        cursorBlockX = blockX;
        cursorBlockZ = blockZ;
        hasCursor = true;
    }

    /** Chamado no tick do cliente somente enquanto a tela aberta é a GuiMap. */
    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            resetSession();
            return;
        }

        String playerDimension = player.level().dimension().location().toString();
        if (lastPlayerDimension != null && !lastPlayerDimension.equals(playerDimension)) {
            // Jogador trocou de dimensão: limpa tooltip/pendências/cache temporários.
            clearHoverData();
        }
        lastPlayerDimension = playerDimension;

        long now = System.nanoTime();
        if (awaitingResponse && now - inFlightSentNs > RESPONSE_TIMEOUT_NS) {
            awaitingResponse = false;
            inFlightRequestId = -1;
            inFlightKey = null;
            inFlightSentNs = 0L;
        }
        pump(now);
    }

    /** Chamado no tick do cliente quando o mapa em tela cheia não está aberto. */
    public static void onMapClosed() {
        if (!hasCursor && !awaitingResponse && CACHE.isEmpty() && lastMapDimension == null
                && SEND_TIMES.isEmpty() && lastPlayerDimension == null) {
            return;
        }
        resetSession();
    }

    /** Chamado ao desconectar. */
    public static void onDisconnect() {
        resetSession();
    }

    /**
     * Recebe a resposta do servidor (já na thread do cliente). Respostas que não correspondem à
     * consulta em andamento (atrasadas ou de outra posição/dimensão) são descartadas.
     */
    public static void onResponse(HoverResponsePacket msg) {
        if (msg == null) {
            return;
        }
        long now = System.nanoTime();
        if (!awaitingResponse || msg.requestId() != inFlightRequestId) {
            return;
        }

        PosKey key = inFlightKey;
        awaitingResponse = false;
        inFlightRequestId = -1;
        inFlightKey = null;
        inFlightSentNs = 0L;

        if (key == null || !key.dimension().equals(msg.dimension())
                || key.x() != msg.blockX() || key.z() != msg.blockZ()) {
            return;
        }

        HoverTooltipResult result = msg.result() == null ? HoverTooltipResult.EMPTY : msg.result();
        Component line = null;
        DungeonTooltipElement element = null;
        if (result.active()) {
            line = ClientDifficultyState.buildDifficultyLine(result.typeName(), result.translationKey(), result.level());
            element = new DungeonTooltipElement(key.dimension(), key.x(), key.z(), line);
        }
        cachePut(key, new CachedHover(result, line, element, now + CACHE_TTL_NS));

        // O cursor pode ter mudado durante a espera; só a posição mais recente é considerada.
        pump(now);
    }

    /** Elemento de tooltip ativo para o cursor atual, ou {@code null}. */
    public static DungeonTooltipElement getActiveTooltip() {
        if (!hasCursor) {
            return null;
        }
        PosKey key = new PosKey(cursorDimension, cursorBlockX, cursorBlockZ);
        CachedHover cached = cacheGetValid(key, System.nanoTime());
        if (cached == null || !cached.result().active() || cached.element() == null) {
            return null;
        }
        return cached.element();
    }

    public static boolean isCurrentBlock(String dimension, int blockX, int blockZ) {
        return hasCursor && cursorBlockX == blockX && cursorBlockZ == blockZ && cursorDimension.equals(dimension);
    }

    public static boolean isTooltipValid(DungeonTooltipElement element) {
        if (element == null || !isCurrentBlock(element.dimension(), element.blockX(), element.blockZ())) {
            return false;
        }
        CachedHover cached = cacheGetValid(
                new PosKey(element.dimension(), element.blockX(), element.blockZ()), System.nanoTime());
        return cached != null && cached.result().active() && cached.element() != null;
    }

    private static void pump(long now) {
        if (!hasCursor || awaitingResponse) {
            return;
        }

        PosKey key = new PosKey(cursorDimension, cursorBlockX, cursorBlockZ);
        if (cacheGetValid(key, now) != null) {
            return; // cache ainda válido (positivo ou negativo)
        }
        if (!canSendNow(now)) {
            return;
        }

        int requestId = ++nextRequestId;
        awaitingResponse = true;
        inFlightRequestId = requestId;
        inFlightKey = key;
        inFlightSentNs = now;
        lastSendNs = now;
        SEND_TIMES.addLast(now);
        NetworkHandler.sendHoverRequest(key.dimension(), key.x(), key.z(), requestId);
    }

    private static boolean canSendNow(long now) {
        if (lastSendNs != Long.MIN_VALUE && now - lastSendNs < MIN_SEND_INTERVAL_NS) {
            return false;
        }
        long cutoff = now - RATE_WINDOW_NS;
        while (!SEND_TIMES.isEmpty() && SEND_TIMES.peekFirst() <= cutoff) {
            SEND_TIMES.pollFirst();
        }
        return SEND_TIMES.size() < MAX_REQUESTS_PER_SECOND;
    }

    private static CachedHover cacheGetValid(PosKey key, long now) {
        CachedHover cached = CACHE.get(key);
        if (cached == null) {
            return null;
        }
        if (now - cached.expiresAtNs() >= 0L) {
            CACHE.remove(key);
            return null;
        }
        return cached;
    }

    private static void cachePut(PosKey key, CachedHover value) {
        CACHE.put(key, value);
        while (CACHE.size() > CACHE_MAX_ENTRIES) {
            Iterator<Map.Entry<PosKey, CachedHover>> iterator = CACHE.entrySet().iterator();
            if (!iterator.hasNext()) {
                break;
            }
            iterator.next();
            iterator.remove();
        }
    }

    private static void clearHoverData() {
        CACHE.clear();
        awaitingResponse = false;
        inFlightRequestId = -1;
        inFlightKey = null;
        inFlightSentNs = 0L;
    }

    private static void resetSession() {
        hasCursor = false;
        cursorDimension = "";
        cursorBlockX = 0;
        cursorBlockZ = 0;
        lastMapDimension = null;
        lastPlayerDimension = null;
        SEND_TIMES.clear();
        lastSendNs = Long.MIN_VALUE;
        clearHoverData();
    }

    private record PosKey(String dimension, int x, int z) {
    }

    private record CachedHover(HoverTooltipResult result, Component line,
                               DungeonTooltipElement element, long expiresAtNs) {
    }
}
