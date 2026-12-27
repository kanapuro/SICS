package com.kanapuro.stayincharacter;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;

public final class StayInCharacterClient implements ClientModInitializer {
    private static final KeyMapping TOGGLE_STATUS = new KeyMapping(
            "key.stayincharacter.toggle",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.stayincharacter");

    @Override
    public void onInitializeClient() {
        ClientConfig.load();
        KeyBindingHelper.registerKeyBinding(TOGGLE_STATUS);

        ClientPlayNetworking.registerGlobalReceiver(StayInCharacter.STATUS_SYNC_CHANNEL,
                (client, handler, buffer, responseSender) -> {
                    if (buffer.readableBytes() != 17) {
                        throw new IllegalArgumentException("Expected a UUID and one status byte");
                    }
                    var playerId = buffer.readUUID();
                    StayInCharacter.Status status = StayInCharacter.Status.byId(buffer.readByte());
                    client.execute(() -> StayInCharacter.applyClientStatus(playerId, status));
                });

        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> registerClientCommands(dispatcher));
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
            if (!shouldShowStatuses() || sender == null) {
                return true;
            }

            StayInCharacter.Status status = StayInCharacter.getClientStatus(sender.getId());
            if (status == StayInCharacter.Status.NONE) {
                return true;
            }

            Minecraft client = Minecraft.getInstance();
            client.gui.getChat().addMessage(prefixStatus(status, message));
            return false;
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> StayInCharacter.clearClientStatuses());
    }

    private void onClientTick(Minecraft client) {
        if (client.player == null) {
            return;
        }

        while (TOGGLE_STATUS.consumeClick()) {
            Player player = client.player;
            StayInCharacter.Status next = StayInCharacter.getClientStatus(player.getUUID()).toggled();
            FriendlyByteBuf buffer = PacketByteBufs.create();
            buffer.writeByte(next.id());
            ClientPlayNetworking.send(StayInCharacter.SET_STATUS_CHANNEL, buffer);
        }
    }

    private void registerClientCommands(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("rpvisibility")
                .executes(context -> setStatusVisibility(!shouldShowStatuses()))
                .then(ClientCommandManager.literal("on")
                        .executes(context -> setStatusVisibility(true)))
                .then(ClientCommandManager.literal("off")
                        .executes(context -> setStatusVisibility(false))));
    }

    private int setStatusVisibility(boolean visible) {
        ClientConfig.setShowStatuses(visible);
        Component confirmation = Component.literal(
                "IC/OOC markers are now " + (visible ? "visible." : "hidden."));
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            client.player.sendSystemMessage(confirmation);
        }
        return 1;
    }

    public static boolean shouldShowStatuses() {
        return ClientConfig.showStatuses();
    }

    public static Component prefixStatus(StayInCharacter.Status status, Component content) {
        return Component.empty()
                .append(Component.literal(status.label()).withStyle(style -> style.withColor(status.color())))
                .append(" ")
                .append(content.copy());
    }
}
