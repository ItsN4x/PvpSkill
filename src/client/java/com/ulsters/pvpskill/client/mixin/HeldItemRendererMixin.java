package com.ulsters.pvpskill.client.mixin;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies the configured first-person held-item transforms (offset / scale / rotation, per hand)
 * before the item is rendered. Offsets are in pixels (1/16 block); rotations are degrees.
 * <p>
 * X offset and Y rotation are mirrored for the left arm so that "right = outward" feels intuitive
 * regardless of which hand or main-arm setting is active.
 */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {

	@Inject(
		method = "renderFirstPersonItem(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
		at = @At("HEAD")
	)
	private void pvpskill$applyTransform(net.minecraft.client.network.AbstractClientPlayerEntity player,
	                                     float tickDelta, float pitch, Hand hand,
	                                     float swingProgress, net.minecraft.item.ItemStack item,
	                                     float equipProgress, MatrixStack matrices,
	                                     net.minecraft.client.render.VertexConsumerProvider vcp, int light,
	                                     CallbackInfo ci) {
		PvpSkillConfig config = PvpSkillClient.config();
		if (config == null) return;

		Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
		boolean main = hand == Hand.MAIN_HAND;
		float signX = arm == Arm.LEFT ? -1f : 1f;

		float ox = (main ? config.mainHandOffsetX : config.offHandOffsetX) / 16.0f;
		float oy = (main ? config.mainHandOffsetY : config.offHandOffsetY) / 16.0f;
		float oz = (main ? config.mainHandOffsetZ : config.offHandOffsetZ) / 16.0f;
		if (ox != 0f || oy != 0f || oz != 0f) {
			matrices.translate(ox * signX, oy, oz);
		}

		float rx = main ? config.mainHandRotX : config.offHandRotX;
		float ry = main ? config.mainHandRotY : config.offHandRotY;
		float rz = main ? config.mainHandRotZ : config.offHandRotZ;
		if (rx != 0f) matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rx));
		if (ry != 0f) matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ry * signX));
		if (rz != 0f) matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rz * signX));

		float sx = main ? config.mainHandScaleX : config.offHandScaleX;
		float sy = main ? config.mainHandScaleY : config.offHandScaleY;
		float sz = main ? config.mainHandScaleZ : config.offHandScaleZ;
		if (sx != 1f || sy != 1f || sz != 1f) {
			matrices.scale(sx, sy, sz);
		}
	}
}
