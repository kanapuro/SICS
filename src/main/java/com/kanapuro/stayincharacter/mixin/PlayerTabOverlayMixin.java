package com.kanapuro.stayincharacter.mixin;

import com.kanapuro.stayincharacter.StayInCharacter;
import com.kanapuro.stayincharacter.StayInCharacterClient;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
    private void stayincharacter$prefixTabListName(
            PlayerInfo playerInfo, CallbackInfoReturnable<Component> callback) {
        if (!StayInCharacterClient.shouldShowStatuses()) {
            return;
        }

        StayInCharacter.Status status = StayInCharacter.getClientStatus(playerInfo.getProfile().getId());
        if (status != StayInCharacter.Status.NONE) {
            callback.setReturnValue(StayInCharacterClient.prefixStatus(status, callback.getReturnValue()));
        }
    }
}
