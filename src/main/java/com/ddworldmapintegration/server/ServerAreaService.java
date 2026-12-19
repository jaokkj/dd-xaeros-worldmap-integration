package com.ddworldmapintegration.server;

import com.ddworldmapintegration.DdWorldMapIntegrationMod;
import com.ddworldmapintegration.network.AreaEntry;
import com.ddworldmapintegration.network.AreaSyncRequestPacket;
import com.ddworldmapintegration.network.NetworkHandler;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.dungeon_difficulty.logic.Difficulty;
import net.dungeon_difficulty.logic.PatternMatching;
import net.dungeon_difficulty.logic.ScalingGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Índice alfa de áreas reais de estruturas/dungeons confirmadas pelo Dungeon Difficulty.
 *
 * <p><b>Descoberta sem varredura e sem carregar chunks:</b> estruturas são coletadas apenas em
 * {@code ChunkEvent.Load}, lendo {@code chunk.getAllStarts()} do chunk que já está sendo carregado.
 * A confirmação (tipo/nível via DD) acontece depois, no tick do servidor, somente quando o chunk de
 * avaliação e todos os chunks de início referenciados por ele já estão carregados
 * ({@code ServerChunkCache.getChunkNow}, que não carrega/gera). Nenhum chunk é carregado ou gerado
 * pelo índice.</p>
 *
 * <p>Memória e tráfego: índice LRU com no máximo {@value #MAX_SERVER_AREAS} áreas, TTL de
 * {@value #TTL_SECONDS} s (revalidado enquanto os chunks continuam carregados), fila pendente
 * limitada, no máximo {@value #MAX_CONFIRM_PER_TICK} confirmações por tick e respostas de
 * sincronização com no máximo {@value #MAX_AREAS_PER_RESPONSE} áreas.</p>
 */
public final class ServerAreaService {
    public static final int MAX_SERVER_AREAS = 1024;
    public static final int MAX_PENDING = 1024;
    public static final int TTL_SECONDS = 300;
    public static final long AREA_TTL_NS = TTL_SECONDS * 1_000_000_000L;
    public static final long REVALIDATE_WINDOW_NS = 30_000_000_000L;
    public static final int MAX_CONFIRM_PER_TICK = 4;
    public static final int MAX_AREAS_PER_RESPONSE = AreaEntry.MAX_AREAS_PER_RESPONSE;
    public static final int MAX_SYNC_REQUESTS_PER_SECOND = 2;
    public static final long SYNC_RATE_WINDOW_NS = 1_000_000_000L;
    public static final int MAX_COORD = AreaEntry.MAX_COORD;

    private static final LinkedHashMap<AreaKey, IndexedArea> INDEX = new LinkedHashMap<>(64, 0.75f, true);
    private static final ArrayDeque<PendingStart> PENDING = new ArrayDeque<>();
    private static final Set<AreaKey> PENDING_KEYS = new HashSet<>();
    private static final Map<UUID, ArrayDeque<Long>> SYNC_REQUEST_TIMES = new HashMap<>();
    private static long tickCounter = 0L;
    private static boolean failureLogged = false;

    private ServerAreaService() {
    }

    /** Chamado em {@code ChunkEvent.Load} para um chunk do servidor já carregado. */
    public static synchronized void onChunkLoad(ServerLevel level, ChunkAccess chunk) {
        if (level == null || chunk == null) {
            return;
        }
        Map<Structure, StructureStart> starts = chunk.getAllStarts();
        if (starts.isEmpty()) {
            return;
        }

        Registry<Structure> registry;
        try {
            registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        } catch (RuntimeException e) {
            return;
        }

        ResourceLocation dimensionId = level.dimension().location();
        int startChunkX = chunk.getPos().x;
        int startChunkZ = chunk.getPos().z;

        for (Map.Entry<Structure, StructureStart> entry : starts.entrySet()) {
            StructureStart start = entry.getValue();
            if (start == null || !start.isValid()) {
                continue;
            }
            ResourceLocation structureId = registry.getKey(entry.getKey());
            if (structureId == null) {
                continue;
            }
            BoundingBox box = start.getBoundingBox();
            AreaKey key = new AreaKey(dimensionId, structureId,
                    box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
            enqueue(new PendingStart(key, startChunkX, startChunkZ));
        }
    }

    private static void enqueue(PendingStart candidate) {
        if (PENDING_KEYS.contains(candidate.key()) || PENDING.size() >= MAX_PENDING) {
            return;
        }
        PENDING_KEYS.add(candidate.key());
        PENDING.addLast(candidate);
    }

    /** Chamado no tick do servidor: revalida, confirma e limpa entradas vencidas. */
    public static synchronized void onServerTick(MinecraftServer server) {
        if (server == null) {
            return;
        }
        long now = System.nanoTime();
        tickCounter++;
        if (tickCounter % 20L == 0L) {
            pruneExpired(now);
            scheduleRevalidations(now);
        }

        int processed = 0;
        while (processed < MAX_CONFIRM_PER_TICK && !PENDING.isEmpty()) {
            PendingStart candidate = PENDING.pollFirst();
            PENDING_KEYS.remove(candidate.key());
            processed++;
            processCandidate(server, candidate, now);
        }
    }

    private static void pruneExpired(long now) {
        Iterator<Map.Entry<AreaKey, IndexedArea>> iterator = INDEX.entrySet().iterator();
        while (iterator.hasNext()) {
            IndexedArea area = iterator.next().getValue();
            if (now - area.expiresAtNs() >= 0L) {
                iterator.remove();
            }
        }
    }

    private static void scheduleRevalidations(long now) {
        for (IndexedArea area : INDEX.values()) {
            if (area.expiresAtNs() - now <= REVALIDATE_WINDOW_NS && !PENDING_KEYS.contains(area.key())) {
                enqueue(new PendingStart(area.key(), area.startChunkX(), area.startChunkZ()));
                if (PENDING.size() >= MAX_PENDING) {
                    break;
                }
            }
        }
    }

    private static void processCandidate(MinecraftServer server, PendingStart candidate, long now) {
        AreaKey key = candidate.key();
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, key.dimension()));
        if (level == null) {
            INDEX.remove(key);
            return;
        }

        BlockPos evalPos = findEvaluationPos(level, key, candidate.startChunkX(), candidate.startChunkZ());
        if (evalPos == null) {
            return; // chunk de avaliação ou algum chunk de início não está carregado; não carrega nada
        }
        LevelChunk evalChunk = level.getChunkSource().getChunkNow(evalPos.getX() >> 4, evalPos.getZ() >> 4);
        if (evalChunk == null || !referencedStartChunksLoaded(level, evalChunk)) {
            return;
        }

        try {
            PatternMatching.LocationData locationData = PatternMatching.LocationData.create(level, evalPos);
            PatternMatching.DifficultySearchResult result = PatternMatching.getDifficultyResult(
                    locationData, null, ScalingGoal.ENTITY, level);

            boolean confirmed = result != null
                    && result.difficulty() != null
                    && result.difficulty().isValid()
                    && result.match() != null
                    && result.match().scope() == PatternMatching.LocationData.Scope.STRUCTURE
                    && key.structureId().equals(result.matchId());

            if (confirmed) {
                Difficulty difficulty = result.difficulty();
                String typeName = difficulty.type() != null && difficulty.type().name != null
                        ? difficulty.type().name
                        : "";
                String translationKey = difficulty.typeTranslationKey();
                putArea(new IndexedArea(key, candidate.startChunkX(), candidate.startChunkZ(),
                        typeName, translationKey == null ? "" : translationKey, difficulty.level(),
                        now + AREA_TTL_NS));
            } else {
                // Avaliado com os chunks carregados e o DD não confirmou esta estrutura: remove.
                INDEX.remove(key);
            }
        } catch (LinkageError | RuntimeException e) {
            if (!failureLogged) {
                failureLogged = true;
                DdWorldMapIntegrationMod.LOGGER.error(
                        "Falha ao confirmar uma área de estrutura no Dungeon Difficulty; a área não será colorida.", e);
            }
        }
    }

    private static BlockPos findEvaluationPos(ServerLevel level, AreaKey key, int startChunkX, int startChunkZ) {
        if (level.getChunkSource().getChunkNow(startChunkX, startChunkZ) != null) {
            BlockPos pos = positionInChunkIntersection(level, key, startChunkX, startChunkZ);
            if (pos != null) {
                return pos;
            }
        }

        int firstChunkX = key.minX() >> 4;
        int lastChunkX = key.maxX() >> 4;
        int firstChunkZ = key.minZ() >> 4;
        int lastChunkZ = key.maxZ() >> 4;
        long chunkCount = (long) (lastChunkX - firstChunkX + 1) * (long) (lastChunkZ - firstChunkZ + 1);
        if (chunkCount <= 0 || chunkCount > 128L) {
            return null; // estruturas muito extensas: não faz varredura ampla
        }
        for (int chunkZ = firstChunkZ; chunkZ <= lastChunkZ; chunkZ++) {
            for (int chunkX = firstChunkX; chunkX <= lastChunkX; chunkX++) {
                if (level.getChunkSource().getChunkNow(chunkX, chunkZ) != null) {
                    BlockPos pos = positionInChunkIntersection(level, key, chunkX, chunkZ);
                    if (pos != null) {
                        return pos;
                    }
                }
            }
        }
        return null;
    }

    private static BlockPos positionInChunkIntersection(ServerLevel level, AreaKey key, int chunkX, int chunkZ) {
        int chunkMinX = chunkX << 4;
        int chunkMaxX = chunkMinX + 15;
        int chunkMinZ = chunkZ << 4;
        int chunkMaxZ = chunkMinZ + 15;

        int x1 = Math.max(key.minX(), chunkMinX);
        int x2 = Math.min(key.maxX(), chunkMaxX);
        int z1 = Math.max(key.minZ(), chunkMinZ);
        int z2 = Math.min(key.maxZ(), chunkMaxZ);
        if (x1 > x2 || z1 > z2) {
            return null;
        }

        int y1 = Math.max(key.minY(), level.getMinBuildHeight());
        int y2 = Math.min(key.maxY(), level.getMaxBuildHeight() - 1);
        if (y1 > y2) {
            return null;
        }
        int y = Mth.clamp(y1 + (y2 - y1) / 2, y1, y2);
        return new BlockPos(x1 + (x2 - x1) / 2, y, z1 + (z2 - z1) / 2);
    }

    private static boolean referencedStartChunksLoaded(ServerLevel level, LevelChunk chunk) {
        for (LongSet starts : chunk.getAllReferences().values()) {
            LongIterator iterator = starts.iterator();
            while (iterator.hasNext()) {
                long packed = iterator.nextLong();
                int startChunkX = ChunkPos.getX(packed);
                int startChunkZ = ChunkPos.getZ(packed);
                if (level.getChunkSource().getChunkNow(startChunkX, startChunkZ) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void putArea(IndexedArea area) {
        INDEX.put(area.key(), area);
        if (INDEX.size() > MAX_SERVER_AREAS) {
            Iterator<Map.Entry<AreaKey, IndexedArea>> iterator = INDEX.entrySet().iterator();
            if (iterator.hasNext()) {
                iterator.next();
                iterator.remove();
            }
        }
    }

    /** Responde a uma solicitação de sincronização de áreas visíveis (C → S). */
    public static synchronized void handleSyncRequest(ServerPlayer player, AreaSyncRequestPacket msg) {
        if (player == null || player.isRemoved() || msg == null) {
            return;
        }
        long now = System.nanoTime();
        if (!allowSyncRequest(player.getUUID(), now)) {
            return; // excesso rejeitado sem varrer o índice nem responder
        }

        String dimensionString = msg.dimension();
        ResourceLocation dimensionId = dimensionString == null || dimensionString.isEmpty()
                ? null
                : ResourceLocation.tryParse(dimensionString);
        if (dimensionId == null || !isValidRectangle(msg.minX(), msg.minZ(), msg.maxX(), msg.maxZ())) {
            return;
        }

        int minX = msg.minX();
        int minZ = msg.minZ();
        int maxX = msg.maxX();
        int maxZ = msg.maxZ();
        String dim = msg.dimension();

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        if (server.getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId)) == null) {
            NetworkHandler.sendAreaSyncResponse(player, msg.requestId(), dim, minX, minZ, maxX, maxZ,
                    List.of(), false);
            return;
        }

        List<IndexedArea> matches = new ArrayList<>();
        for (IndexedArea area : INDEX.values()) {
            if (now - area.expiresAtNs() >= 0L) {
                continue;
            }
            AreaKey key = area.key();
            if (!key.dimension().equals(dimensionId)) {
                continue;
            }
            if (key.maxX() < minX || key.minX() > maxX || key.maxZ() < minZ || key.minZ() > maxZ) {
                continue;
            }
            matches.add(area);
        }

        boolean truncated = matches.size() > MAX_AREAS_PER_RESPONSE;
        if (truncated) {
            double centerX = (minX + (double) maxX) * 0.5;
            double centerZ = (minZ + (double) maxZ) * 0.5;
            matches.sort(Comparator.comparingDouble(a -> distanceSquaredToCenter(a.key(), centerX, centerZ)));
            matches = new ArrayList<>(matches.subList(0, MAX_AREAS_PER_RESPONSE));
        }

        List<AreaEntry> entries = new ArrayList<>(matches.size());
        for (IndexedArea area : matches) {
            long remainingNs = area.expiresAtNs() - now;
            if (remainingNs <= 0L) {
                continue;
            }
            int ttlSeconds = (int) Math.min(AreaEntry.MAX_TTL_SECONDS,
                    Math.max(1L, (remainingNs + 999_999_999L) / 1_000_000_000L));
            AreaKey key = area.key();
            entries.add(new AreaEntry(
                    key.structureId().toString(),
                    key.minX(), key.minZ(), key.maxX(), key.maxZ(),
                    area.typeName(), area.translationKey(), area.level(), ttlSeconds));
        }

        NetworkHandler.sendAreaSyncResponse(player, msg.requestId(), dim, minX, minZ, maxX, maxZ,
                entries, truncated);
    }

    private static double distanceSquaredToCenter(AreaKey key, double centerX, double centerZ) {
        double areaCenterX = (key.minX() + (double) key.maxX()) * 0.5;
        double areaCenterZ = (key.minZ() + (double) key.maxZ()) * 0.5;
        double dx = areaCenterX - centerX;
        double dz = areaCenterZ - centerZ;
        return dx * dx + dz * dz;
    }

    private static boolean allowSyncRequest(UUID playerId, long now) {
        ArrayDeque<Long> times = SYNC_REQUEST_TIMES.computeIfAbsent(playerId, id -> new ArrayDeque<>());
        long cutoff = now - SYNC_RATE_WINDOW_NS;
        while (!times.isEmpty() && times.peekFirst() <= cutoff) {
            times.pollFirst();
        }
        if (times.size() >= MAX_SYNC_REQUESTS_PER_SECOND) {
            return false;
        }
        times.addLast(now);
        return true;
    }

    private static boolean isValidRectangle(int minX, int minZ, int maxX, int maxZ) {
        return minX <= maxX && minZ <= maxZ
                && minX >= -MAX_COORD && maxX <= MAX_COORD
                && minZ >= -MAX_COORD && maxZ <= MAX_COORD;
    }

    public static synchronized void removePlayer(UUID playerId) {
        SYNC_REQUEST_TIMES.remove(playerId);
    }

    public static synchronized void reset() {
        INDEX.clear();
        PENDING.clear();
        PENDING_KEYS.clear();
        SYNC_REQUEST_TIMES.clear();
        tickCounter = 0L;
        failureLogged = false;
    }

    private record AreaKey(ResourceLocation dimension, ResourceLocation structureId,
                           int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    }

    private record PendingStart(AreaKey key, int startChunkX, int startChunkZ) {
    }

    private record IndexedArea(AreaKey key, int startChunkX, int startChunkZ,
                               String typeName, String translationKey, int level, long expiresAtNs) {
    }
}
