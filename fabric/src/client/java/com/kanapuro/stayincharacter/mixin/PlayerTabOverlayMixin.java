package com.kanapuro.stayincharacter.mixin;

import com.kanapuro.stayincharacter.StayInCharacter;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.kanapuro.stayincharacter.StayInCharacterClient;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
    // Run before cancellable tab-list hooks so other formatting can still compose.
    @ModifyReturnValue(method = "getNameForDisplay", at = @At("RETURN"), order = 500)
    private Component stayincharacter$prefixTabListName(Component name, PlayerInfo playerInfo) {
        if (!StayInCharacterClient.shouldShowStatuses()) {
            return name;
        }

        StayInCharacter.Status status = StayInCharacter.getClientStatus(playerInfo.getProfile().getId());
        return status == StayInCharacter.Status.NONE ? name : StayInCharacterClient.prefixStatus(status, name);
    }
}
