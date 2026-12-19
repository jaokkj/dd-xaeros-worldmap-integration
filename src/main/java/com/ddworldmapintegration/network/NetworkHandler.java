package com.ddworldmapintegration.network;

import com.ddworldmapintegration.DdWorldMapIntegrationMod;
import com.ddworldmapintegration.client.ClientPacketHandler;
import com.ddworldmapintegration.server.ServerHoverService;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

/**
 * Canal de rede próprio do mod.
 *
 * <ul>
 *   <li>0: S → C snapshot da dificuldade do jogador (indicador junto ao marcador);</li>
 *   <li>1: C → S consulta de tooltip sob o cursor;</li>
 *   <li>2: S → C resposta da consulta de tooltip.</li>
 * </ul>
 */
public final class NetworkHandler {
    /** v2: adiciona consulta/resposta de tooltip sob o cursor (1.1.0). */
    private static final String PROTOCOL_VERSION = "2";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DdWorldMapIntegrationMod.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private static boolean registered = false;

    private NetworkHandler() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;

        CHANNEL.registerMessage(
                0,
                DifficultySyncPacket.class,
                DifficultySyncPacket::encode,
                DifficultySyncPacket::new,
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> ClientPacketHandler.handle(msg.snapshot()));
                    ctx.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(
                1,
                HoverRequestPacket.class,
                HoverRequestPacket::encode,
                HoverRequestPacket::new,
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> ServerHoverService.handleRequest(ctx.get().getSender(), msg));
                    ctx.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(
                2,
                HoverResponsePacket.class,
                HoverResponsePacket::encode,
                HoverResponsePacket::new,
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> ClientPacketHandler.handleHoverResponse(msg));
                    ctx.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendToPlayer(ServerPlayer player, DifficultySnapshot snapshot) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DifficultySyncPacket(snapshot));
    }

    public static void sendHoverRequest(String dimension, int blockX, int blockZ, int requestId) {
        CHANNEL.sendToServer(new HoverRequestPacket(requestId, dimension, blockX, blockZ));
    }

    public static void sendHoverResponse(ServerPlayer player, int requestId, String dimension,
                                         int blockX, int blockZ, HoverTooltipResult result) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new HoverResponsePacket(requestId, dimension, blockX, blockZ, result));
    }
}
