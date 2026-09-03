package com.kanapuro.stayincharacter;

import com.mojang.brigadier.CommandDispatcher;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(StayInCharacter.MOD_ID)
public final class StayInCharacter {
    public static final String MOD_ID = "stayincharacter";

    private static final Map<UUID, Status> SERVER_STATUSES = new ConcurrentHashMap<>();
    private static final Map<UUID, Status> CLIENT_STATUSES = new ConcurrentHashMap<>();
    private int ticksUntilTeamCheck = 20;

    public StayInCharacter(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, RpTeamConfig.SPEC);
        modEventBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
        NeoForge.EVENT_BUS.addListener(this::sendStatusesOnLogin);
        NeoForge.EVENT_BUS.addListener(this::clearStatusOnLogout);
        NeoForge.EVENT_BUS.addListener(this::validateTeamMembership);
        NeoForge.EVENT_BUS.addListener(this::formatTabListName);
    }

    public static Status getClientStatus(UUID playerId) {
        return CLIENT_STATUSES.getOrDefault(playerId, Status.NONE);
    }

    public static Status getServerStatus(UUID playerId) {
        return SERVER_STATUSES.getOrDefault(playerId, Status.NONE);
    }

    public static void clearClientStatuses() {
        CLIENT_STATUSES.clear();
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(StatusSyncPayload.TYPE, StatusSyncPayload.CODEC, this::handleStatusSync);
        registrar.playToServer(SetStatusPayload.TYPE, SetStatusPayload.CODEC, this::handleSetStatus);
    }

    private void handleStatusSync(StatusSyncPayload payload, IPayloadContext context) {
        if (payload.status() == Status.NONE) {
            CLIENT_STATUSES.remove(payload.playerId());
        } else {
            CLIENT_STATUSES.put(payload.playerId(), payload.status());
        }
    }

    private void handleSetStatus(SetStatusPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && payload.status() != Status.NONE) {
            setStatus(player.createCommandSourceStack(), payload.status());
        }
    }

    private void registerCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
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

    private void sendStatusesOnLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        for (Map.Entry<UUID, Status> entry : SERVER_STATUSES.entrySet()) {
            PacketDistributor.sendToPlayer(player, new StatusSyncPayload(entry.getKey(), entry.getValue()));
        }
    }

    private void clearStatusOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        if (SERVER_STATUSES.remove(player.getUUID()) != null) {
            PacketDistributor.sendToAllPlayers(new StatusSyncPayload(player.getUUID(), Status.NONE));
        }
    }

    private void validateTeamMembership(ServerTickEvent.Post event) {
        if (--ticksUntilTeamCheck > 0) {
            return;
        }
        ticksUntilTeamCheck = 20;

        for (UUID playerId : SERVER_STATUSES.keySet()) {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(playerId);
            if (player != null && !isRoleplayPlayer(player) && SERVER_STATUSES.remove(playerId) != null) {
                player.refreshTabListName();
                PacketDistributor.sendToAllPlayers(new StatusSyncPayload(playerId, Status.NONE));
            } else if (player != null) {
                player.refreshTabListName();
            }
        }
    }

    private void formatTabListName(PlayerEvent.TabListNameFormat event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        Status status = getServerStatus(player.getUUID());
        if (status == Status.NONE || !isRoleplayPlayer(player)) {
            return;
        }

        Component baseName = event.getDisplayName();
        if (baseName == null) {
            baseName = PlayerTeam.formatNameForTeam(player.getTeam(), player.getName());
        }
        event.setDisplayName(Component.empty()
                .append(Component.literal(status.label()).withColor(status.color()))
                .append(" ")
                .append(baseName.copy()));
    }

    private static boolean isRoleplayPlayer(ServerPlayer player) {
        PlayerTeam team = player.getTeam();
        return team != null && team.getName().equals(RpTeamConfig.ROLEPLAY_TEAM.get());
    }

    private int setStatus(CommandSourceStack source, Status status) {
        ServerPlayer player;
        try {
            player = source.getPlayerOrException();
        } catch (Exception exception) {
            source.sendFailure(Component.literal("Only players can use RP status commands."));
            return 0;
        }

        if (status != Status.NONE && !isRoleplayPlayer(player)) {
            source.sendFailure(Component.literal(
                    "RP status is only available to members of vanilla team '"
                            + RpTeamConfig.ROLEPLAY_TEAM.get() + "'."));
            return 0;
        }

        if (status == Status.NONE) {
            SERVER_STATUSES.remove(player.getUUID());
        } else {
            SERVER_STATUSES.put(player.getUUID(), status);
        }

        player.refreshTabListName();
        PacketDistributor.sendToAllPlayers(new StatusSyncPayload(player.getUUID(), status));
        Component confirmation = status == Status.NONE
                ? Component.literal("RP status cleared.")
                : Component.literal("RP status set to " + status.label() + ".");
        source.sendSuccess(() -> confirmation, false);
        return 1;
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

        public String label() {
            return label;
        }

        public int color() {
            return color;
        }

        public Status toggled() {
            return this == IC ? OOC : IC;
        }

        private static Status byId(byte id) {
            for (Status status : values()) {
                if (status.id == id) {
                    return status;
                }
            }
            return NONE;
        }
    }

    public record StatusSyncPayload(UUID playerId, Status status) implements CustomPacketPayload {
        public static final Type<StatusSyncPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(MOD_ID, "status_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, StatusSyncPayload> CODEC =
                StreamCodec.of(StatusSyncPayload::write, StatusSyncPayload::new);

        private StatusSyncPayload(RegistryFriendlyByteBuf buffer) {
            this(buffer.readUUID(), Status.byId(buffer.readByte()));
        }

        private static void write(RegistryFriendlyByteBuf buffer, StatusSyncPayload payload) {
            buffer.writeUUID(payload.playerId());
            buffer.writeByte(payload.status().id);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SetStatusPayload(Status status) implements CustomPacketPayload {
        public static final Type<SetStatusPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(MOD_ID, "set_status"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SetStatusPayload> CODEC =
                StreamCodec.of(SetStatusPayload::write, SetStatusPayload::new);

        private SetStatusPayload(RegistryFriendlyByteBuf buffer) {
            this(Status.byId(buffer.readByte()));
        }

        private static void write(RegistryFriendlyByteBuf buffer, SetStatusPayload payload) {
            buffer.writeByte(payload.status().id);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
