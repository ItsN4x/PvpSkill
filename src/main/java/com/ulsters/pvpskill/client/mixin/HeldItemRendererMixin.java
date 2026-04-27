package com.ulsters.pvpskill.client.mixin;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void pvpskill$applyTransform(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices, OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        float sz;
        float rz;
        PvpSkillConfig config = PvpSkillClient.config();
        if (config == null) {
            return;
        }
        Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        boolean main = hand == Hand.MAIN_HAND;
        float signX = arm == Arm.LEFT ? -1.0f : 1.0f;
        float ox = (main ? config.mainHandOffsetX : config.offHandOffsetX) / 16.0f;
        float oy = (main ? config.mainHandOffsetY : config.offHandOffsetY) / 16.0f;
        float oz = (main ? config.mainHandOffsetZ : config.offHandOffsetZ) / 16.0f;
        if (ox != 0.0f || oy != 0.0f || oz != 0.0f) {
            matrices.translate(ox * signX, oy, oz);
        }
        float rx = main ? config.mainHandRotX : config.offHandRotX;
        float ry = main ? config.mainHandRotY : config.offHandRotY;
        float f = rz = main ? config.mainHandRotZ : config.offHandRotZ;
        if (rx != 0.0f) {
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rx));
        }
        if (ry != 0.0f) {
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ry * signX));
        }
        if (rz != 0.0f) {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rz * signX));
        }
        float sx = main ? config.mainHandScaleX : config.offHandScaleX;
        float sy = main ? config.mainHandScaleY : config.offHandScaleY;
        float f2 = sz = main ? config.mainHandScaleZ : config.offHandScaleZ;
        if (sx != 1.0f || sy != 1.0f || sz != 1.0f) {
            matrices.scale(sx, sy, sz);
        }
    }
}

