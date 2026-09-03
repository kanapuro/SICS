package com.kanapuro.stayincharacter.mixin;

import com.kanapuro.stayincharacter.StayInCharacter;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChatType.class, priority = 1200, remap = false)
public abstract class ChatTypeNameMixin {
    private static final ThreadLocal<StayInCharacter.Status> CURRENT_SENDER_STATUS =
            ThreadLocal.withInitial(() -> StayInCharacter.Status.NONE);

    @Inject(
            method = "bind(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/network/chat/ChatType$Bound;",
            at = @At("HEAD"),
            require = 0)
    private static void stayincharacter$rememberSenderStatus(
            ResourceKey<ChatType> chatType,
            Entity sender,
            CallbackInfoReturnable<ChatType.Bound> callback) {
        StayInCharacter.Status status = sender instanceof ServerPlayer player
                ? StayInCharacter.getServerStatus(player.getUUID())
                : StayInCharacter.Status.NONE;
        CURRENT_SENDER_STATUS.set(status);
    }

    @ModifyArg(
            method = "bind(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/network/chat/Component;)Lnet/minecraft/network/chat/ChatType$Bound;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/chat/ChatType$Bound;<init>(Lnet/minecraft/core/Holder;Lnet/minecraft/network/chat/Component;)V"),
            index = 1,
            require = 0)
    private static Component stayincharacter$prefixSenderName(Component senderName) {
        StayInCharacter.Status status = CURRENT_SENDER_STATUS.get();
        CURRENT_SENDER_STATUS.remove();
        if (status == StayInCharacter.Status.NONE) {
            return senderName;
        }

        return Component.empty()
                .append(Component.literal(status.label()).withColor(status.color()))
                .append(" ")
                .append(senderName.copy());
    }
}
