package com.kanapuro.stayincharacter.mixin;

import com.kanapuro.stayincharacter.StayInCharacter;
import com.kanapuro.stayincharacter.StayInCharacterClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.ClientHooks;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<T extends Entity> {
    @Shadow
    protected EntityRenderDispatcher entityRenderDispatcher;

    @Shadow
    public abstract Font getFont();

    @Inject(method = "renderNameTag", at = @At("HEAD"))
    private void stayincharacter$renderStatusAboveNameplate(
            T entity,
            Component name,
            PoseStack poseStack,
            MultiBufferSource buffers,
            int packedLight,
            float partialTick,
            CallbackInfo callback) {
        if (!(entity instanceof Player player)) {
            return;
        }

        StayInCharacter.Status status = StayInCharacter.getClientStatus(player.getUUID());
        if (!StayInCharacterClient.shouldShowStatuses() || status == StayInCharacter.Status.NONE) {
            return;
        }

        double distanceSquared = this.entityRenderDispatcher.distanceToSqr(entity);
        if (!ClientHooks.isNameplateInRenderDistance(entity, distanceSquared)) {
            return;
        }

        Vec3 attachment = entity.getAttachments().getNullable(
                EntityAttachment.NAME_TAG, 0, entity.getViewYRot(partialTick));
        if (attachment == null) {
            return;
        }

        Component marker = Component.literal(status.label()).withColor(status.color());
        boolean seeThrough = !entity.isDiscrete();
        int nameOffset = "deadmau5".equals(name.getString()) ? -10 : 0;

        poseStack.pushPose();
        poseStack.translate(attachment.x, attachment.y + 0.5, attachment.z);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.scale(0.025F, -0.025F, 0.025F);

        Matrix4f pose = poseStack.last().pose();
        Font font = this.getFont();
        float x = (float) (-font.width(marker) / 2);
        float y = nameOffset - 10.0F;
        float opacity = Minecraft.getInstance().options.getBackgroundOpacity(0.25F);
        int backgroundColor = (int) (opacity * 255.0F) << 24;

        font.drawInBatch(
                marker,
                x,
                y,
                0x20FFFFFF,
                false,
                pose,
                buffers,
                seeThrough ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL,
                backgroundColor,
                packedLight);
        if (seeThrough) {
            font.drawInBatch(
                    marker,
                    x,
                    y,
                    -1,
                    false,
                    pose,
                    buffers,
                    Font.DisplayMode.NORMAL,
                    0,
                    packedLight);
        }

        poseStack.popPose();
    }
}
