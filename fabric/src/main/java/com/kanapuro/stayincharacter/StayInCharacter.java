package com.kanapuro.stayincharacter;

import com.mojang.brigadier.CommandDispatcher;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class StayInCharacter implements ModInitializer {
    public static final String MOD_ID = "stayincharacter";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final ResourceLocation STATUS_SYNC_CHANNEL = new ResourceLocation(MOD_ID, "status_sync");
    public static final ResourceLocation SET_STATUS_CHANNEL = new ResourceLocation(MOD_ID, "set_status");

    private static final StatusSessions SERVER_STATUSES = new StatusSessions();
    private static final Map<UUID, Status> CLIENT_STATUSES = new ConcurrentHashMap<>();

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerCommands(dispatcher));

        ServerPlayNetworking.registerGlobalReceiver(SET_STATUS_CHANNEL,
                (server, player, handler, buffer, responseSender) -> {
                    if (buffer.readableBytes() != 1) {
                        throw new IllegalArgumentException("Expected one status byte");
                    }
                    Status requested = Status.byId(buffer.readByte());
                    server.execute(() -> {
                        if (requested != Status.NONE && server.getPlayerList().getPlayer(player.getUUID()) == player
                                && updateStatus(player, requested) == StatusSessions.Result.CHANGED) {
                            player.sendSystemMessage(confirmation(requested));
                        }
                    });
                });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SERVER_STATUSES.clear());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                sendStatusesOnLogin(handler.player));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                clearStatusOnLogout(handler.player, server));
    }

    public static Status getClientStatus(UUID playerId) {
        return CLIENT_STATUSES.getOrDefault(playerId, Status.NONE);
    }

    public static Status getServerStatus(UUID playerId) {
        return SERVER_STATUSES.get(playerId);
    }

    public static void applyClientStatus(UUID playerId, Status status) {
        if (status == Status.NONE) {
            CLIENT_STATUSES.remove(playerId);
        } else {
            CLIENT_STATUSES.put(playerId, status);
        }
    }

    public static void clearClientStatuses() {
        CLIENT_STATUSES.clear();
    }

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ic")
                .executes(context -> setStatus(context.getSource(), Status.IC)));
        dispatcher.register(Commands.literal("ooc")
                .executes(context -> setStatus(context.getSource(), Status.OOC)));
        dispatcher.register(Commands.literal("rpstatus")
                .then(Commands.literal("off")
                        .executes(context -> setStatus(context.getSource(), Status.NONE)))
                .then(Commands.literal("clear")
                        .executes(context -> setStatus(context.getSource(), Status.NONE))));
    }

    private static void sendStatusesOnLogin(ServerPlayer player) {
        SERVER_STATUSES.forEachActive((id, status) -> sendStatus(player, id, status));
    }

    private static void clearStatusOnLogout(ServerPlayer player, MinecraftServer server) {
        if (!SERVER_STATUSES.logout(player.getUUID())) {
            return;
        }

        // The Fabric disconnect event explicitly says not to send packets to the
        // connection that is closing, so only notify the remaining players.
        for (ServerPlayer recipient : server.getPlayerList().getPlayers()) {
            if (!recipient.getUUID().equals(player.getUUID())) {
                sendStatus(recipient, player.getUUID(), Status.NONE);
            }
        }
    }

    private static int setStatus(CommandSourceStack source, Status status) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Only players can use RP status commands."));
            return 0;
        }
        if (updateStatus(player, status) == StatusSessions.Result.TOO_SOON) {
            source.sendFailure(Component.literal("Wait a moment before changing status again."));
            return 0;
        }
        source.sendSuccess(() -> confirmation(status), false);
        return 1;
    }

    private static StatusSessions.Result updateStatus(ServerPlayer player, Status status) {
        UUID id = player.getUUID();
        int tick = player.serverLevel().getServer().getTickCount();
        StatusSessions.Result result = SERVER_STATUSES.update(id, status, tick);
        if (result == StatusSessions.Result.CHANGED) {
            broadcastStatus(player.serverLevel().getServer(), id, status);
        }
        return result;
    }

    private static Component confirmation(Status status) {
        return status == Status.NONE
                ? Component.literal("RP status cleared.")
                : Component.literal("RP status set to " + status.label() + ".");
    }

    private static void broadcastStatus(MinecraftServer server, UUID playerId, Status status) {
        for (ServerPlayer recipient : server.getPlayerList().getPlayers()) {
            sendStatus(recipient, playerId, status);
        }
    }

    private static void sendStatus(ServerPlayer recipient, UUID playerId, Status status) {
        // A joining client may not have advertised its channels yet.
        FriendlyByteBuf buffer = PacketByteBufs.create();
        buffer.writeUUID(playerId);
        buffer.writeByte(status.id());
        ServerPlayNetworking.send(recipient, STATUS_SYNC_CHANNEL, buffer);
    }

    public enum Status {
        NONE(0, "", 0xFFFFFF),
        IC(1, "[IC]", 0x55FF55),
        OOC(2, "[OOC]", 0xFF5555);

        private final byte id;
        private final String label;
        private final int color;

        Status(int id, String label, int color) {
            this.id = (byte) id;
            this.label = label;
            this.color = color;
        }

        public byte id() {
            return id;
        }

        public String label() {
            return label;
        }

        public int color() {
            return color;
        }

        public Status toggled() {
            return this == IC ? OOC : IC;
        }

        public static Status byId(byte id) {
            for (Status status : values()) {
                if (status.id == id) {
                    return status;
                }
            }
            throw new IllegalArgumentException("Unknown status ID: " + id);
        }
    }
}
