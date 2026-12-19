package com.ddworldmapintegration.server;

import com.ddworldmapintegration.DdWorldMapIntegrationMod;
import com.ddworldmapintegration.network.HoverRequestPacket;
import com.ddworldmapintegration.network.HoverTooltipResult;
import com.ddworldmapintegration.network.NetworkHandler;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.dungeon_difficulty.logic.Difficulty;
import net.dungeon_difficulty.logic.PatternMatching;
import net.dungeon_difficulty.logic.ScalingGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Responde consultas de tooltip sob o cursor do Xaero's World Map.
 *
 * <p><b>Nunca carrega nem gera chunks.</b> Antes de qualquer consulta ao Dungeon Difficulty, exige
 * que o chunk do cursor e todos os chunks de início de estrutura referenciados por ele já estejam
 * carregados no servidor, usando apenas {@code ServerChunkCache.getChunkNow(...)} (que não
 * provoca carregamento). Se algo não estiver carregado, responde negativamente sem consultar o DD
 * e sem colocar o resultado em cache.</p>
 *
 * <p>Para uma coluna X/Z do mapa (o cursor do World Map é 2D), percorre os
 * {@link StructureStart} já referenciados pelo chunk do cursor cujo {@link BoundingBox} contém
 * X/Z; para cada candidato escolhe um Y dentro da própria caixa e pergunta ao DD a dificuldade
 * daquela posição 3D. Só retorna positivo se o DD devolver dificuldade válida com escopo
 * {@code STRUCTURE}. Não estima limites nem usa {@code matchId} como área.</p>
 */
public final class ServerHoverService {
    /** Limite independente do servidor: até 6 solicitações aceitas por segundo por jogador. */
    public static final int MAX_REQUESTS_PER_SECOND = 6;
    public static final long RATE_WINDOW_NS = 1_000_000_000L;
    public static final long CACHE_TTL_NS = 10_000_000_000L;
    public static final int CACHE_MAX_ENTRIES = 256;
    public static final int MAX_COORD = 30_000_000;

    private static final Map<UUID, ArrayDeque<Long>> REQUEST_TIMES = new HashMap<>();
    private static final LinkedHashMap<PosKey, CachedResult> CACHE = new LinkedHashMap<>(32, 0.75f, true);
    private static boolean failureLogged = false;

    private ServerHoverService() {
    }

    public static void handleRequest(ServerPlayer player, HoverRequestPacket msg) {
        if (player == null || player.isRemoved() || msg == null) {
            return;
        }

        long now = System.nanoTime();
        // Limite por jogador aplicado antes de qualquer validação/consulta; excessos são rejeitados.
        if (!allowRequest(player.getUUID(), now)) {
            return;
        }

        String dimensionString = msg.dimension();
        ResourceLocation dimensionId = dimensionString == null || dimensionString.isEmpty()
                ? null
                : ResourceLocation.tryParse(dimensionString);
        if (dimensionId == null || !isValidCoordinate(msg.blockX()) || !isValidCoordinate(msg.blockZ())) {
            return;
        }

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }

        ResourceKey<Level> dimensionKey = ResourceKey.create(Registries.DIMENSION, dimensionId);
        ServerLevel level = server.getLevel(dimensionKey);
        if (level == null) {
            reply(player, msg, dimensionString, HoverTooltipResult.EMPTY);
            return;
        }

        PosKey key = new PosKey(dimensionId, msg.blockX(), msg.blockZ());
        HoverTooltipResult cached = cacheGet(key, now);
        if (cached != null) {
            reply(player, msg, dimensionString, cached);
            return;
        }

        int chunkX = msg.blockX() >> 4;
        int chunkZ = msg.blockZ() >> 4;

        // Acesso que NÃO carrega/gera: retorna null se o chunk não estiver carregado.
        LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
        if (chunk == null) {
            reply(player, msg, dimensionString, HoverTooltipResult.EMPTY);
            return;
        }

        // O DD chama StructureManager.startsForStructure(...), que faz level.getChunk(startChunk,
        // STRUCTURE_STARTS) e poderia carregar chunks vizinhos. Só prosseguimos se todos os chunks
        // de início referenciados pelo chunk do cursor já estiverem carregados.
        if (!referencedStartChunksLoaded(level, chunk)) {
            reply(player, msg, dimensionString, HoverTooltipResult.EMPTY);
            return;
        }

        HoverTooltipResult result;
        try {
            result = queryDungeon(level, msg.blockX(), msg.blockZ());
        } catch (LinkageError | RuntimeException e) {
            if (!failureLogged) {
                failureLogged = true;
                DdWorldMapIntegrationMod.LOGGER.error(
                        "Falha ao consultar a dificuldade sob o cursor no Dungeon Difficulty; "
                                + "respondendo sem tooltip.", e);
            }
            result = HoverTooltipResult.EMPTY;
        }

        cachePut(key, result, now);
        reply(player, msg, dimensionString, result);
    }

    private static void reply(ServerPlayer player, HoverRequestPacket msg, String dimensionString,
                              HoverTooltipResult result) {
        NetworkHandler.sendHoverResponse(player, msg.requestId(), dimensionString, msg.blockX(), msg.blockZ(), result);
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

    private static HoverTooltipResult queryDungeon(ServerLevel level, int blockX, int blockZ) {
        List<StructureStart> starts = level.structureManager()
                .startsForStructure(new ChunkPos(blockX >> 4, blockZ >> 4), structure -> true);

        for (StructureStart start : starts) {
            BoundingBox box = start.getBoundingBox();
            if (blockX < box.minX() || blockX > box.maxX() || blockZ < box.minZ() || blockZ > box.maxZ()) {
                continue;
            }

            // O cursor do World Map é 2D (X/Z). Escolhe um Y dentro da caixa real da estrutura
            // para consultar o DD em uma posição 3D que pertence a ela.
            int y = Mth.clamp(box.minY(), level.getMinBuildHeight(), level.getMaxBuildHeight() - 1);
            BlockPos pos = new BlockPos(blockX, y, blockZ);
            if (!box.isInside(pos)) {
                continue;
            }

            PatternMatching.LocationData locationData = PatternMatching.LocationData.create(level, pos);
            PatternMatching.DifficultySearchResult search = PatternMatching.getDifficultyResult(
                    locationData, null, ScalingGoal.ENTITY, level);
            if (search == null || search.difficulty() == null || !search.difficulty().isValid()) {
                continue;
            }
            if (search.match() == null
                    || search.match().scope() != PatternMatching.LocationData.Scope.STRUCTURE) {
                continue;
            }

            Difficulty difficulty = search.difficulty();
            String typeName = difficulty.type() != null && difficulty.type().name != null
                    ? difficulty.type().name
                    : "";
            String translationKey = difficulty.typeTranslationKey();
            return HoverTooltipResult.positive(
                    typeName,
                    translationKey == null ? "" : translationKey,
                    difficulty.level());
        }

        return HoverTooltipResult.EMPTY;
    }

    private static boolean allowRequest(UUID playerId, long now) {
        ArrayDeque<Long> times = REQUEST_TIMES.computeIfAbsent(playerId, id -> new ArrayDeque<>());
        long cutoff = now - RATE_WINDOW_NS;
        while (!times.isEmpty() && times.peekFirst() <= cutoff) {
            times.pollFirst();
        }
        if (times.size() >= MAX_REQUESTS_PER_SECOND) {
            return false;
        }
        times.addLast(now);
        return true;
    }

    private static boolean isValidCoordinate(int coordinate) {
        return coordinate >= -MAX_COORD && coordinate <= MAX_COORD;
    }

    private static HoverTooltipResult cacheGet(PosKey key, long now) {
        CachedResult cached = CACHE.get(key);
        if (cached == null) {
            return null;
        }
        if (now - cached.expiresAtNs() >= 0L) {
            CACHE.remove(key);
            return null;
        }
        return cached.result();
    }

    private static void cachePut(PosKey key, HoverTooltipResult result, long now) {
        CACHE.put(key, new CachedResult(result, now + CACHE_TTL_NS));
        if (CACHE.size() > CACHE_MAX_ENTRIES) {
            Iterator<Map.Entry<PosKey, CachedResult>> iterator = CACHE.entrySet().iterator();
            if (iterator.hasNext()) {
                iterator.next();
                iterator.remove();
            }
        }
    }

    public static void removePlayer(UUID playerId) {
        REQUEST_TIMES.remove(playerId);
    }

    public static void reset() {
        REQUEST_TIMES.clear();
        CACHE.clear();
        failureLogged = false;
    }

    private record PosKey(ResourceLocation dimension, int x, int z) {
    }

    private record CachedResult(HoverTooltipResult result, long expiresAtNs) {
    }
}
