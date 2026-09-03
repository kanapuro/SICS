package com.kanapuro.stayincharacter;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.client.KeyMapping;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@Mod(value = StayInCharacter.MOD_ID, dist = Dist.CLIENT)
public final class StayInCharacterClient {
    private static final KeyMapping TOGGLE_STATUS = new KeyMapping(
            "key.stayincharacter.toggle",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.stayincharacter");

    public StayInCharacterClient(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        modEventBus.addListener(this::registerKeyMappings);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
        NeoForge.EVENT_BUS.addListener(this::registerClientCommands);
        NeoForge.EVENT_BUS.addListener(this::onClientChatReceived);
        NeoForge.EVENT_BUS.addListener(this::onClientLogout);
    }

    private void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_STATUS);
    }

    private void onClientTick(ClientTickEvent.Post event) {
        if (!TOGGLE_STATUS.consumeClick() || net.minecraft.client.Minecraft.getInstance().player == null) {
            return;
        }

        Player player = net.minecraft.client.Minecraft.getInstance().player;
        StayInCharacter.Status next = StayInCharacter.getClientStatus(player.getUUID()).toggled();
        PacketDistributor.sendToServer(new StayInCharacter.SetStatusPayload(next));
    }

    private void registerClientCommands(RegisterClientCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("rpvisibility")
                .executes(context -> setStatusVisibility(!shouldShowStatuses()))
                .then(Commands.literal("on")
                        .executes(context -> setStatusVisibility(true)))
                .then(Commands.literal("off")
                        .executes(context -> setStatusVisibility(false))));
    }

    private int setStatusVisibility(boolean visible) {
        ClientConfig.SHOW_STATUSES.set(visible);
        ClientConfig.SPEC.save();
        Component confirmation = Component.literal(
                "IC/OOC markers are now " + (visible ? "visible." : "hidden."));
        net.minecraft.client.Minecraft.getInstance().player.sendSystemMessage(confirmation);
        return 1;
    }

    private void onClientChatReceived(ClientChatReceivedEvent.Player event) {
        if (!shouldShowStatuses()) {
            return;
        }

        StayInCharacter.Status status = StayInCharacter.getClientStatus(event.getSender());
        if (status == StayInCharacter.Status.NONE) {
            return;
        }

        event.setMessage(prefixStatus(status, event.getMessage()));
    }

    public static boolean shouldShowStatuses() {
        return ClientConfig.SHOW_STATUSES.get();
    }

    public static Component prefixStatus(StayInCharacter.Status status, Component content) {
        return Component.empty()
                .append(Component.literal(status.label()).withColor(status.color()))
                .append(" ")
                .append(content.copy());
    }

    private void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        StayInCharacter.clearClientStatuses();
    }
}
