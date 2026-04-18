package com.ulsters.pvpskill.client.mixin;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies the configured first-person held-item offset (x/y/z, per hand) before the item is rendered.
 * Offsets are in pixels (1/16 block) for intuitive small adjustments.
 */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {

	@Inject(
		method = "renderFirstPersonItem(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
		at = @At("HEAD")
	)
	private void pvpskill$applyOffset(net.minecraft.client.network.AbstractClientPlayerEntity player,
	                                  float tickDelta, float pitch, net.minecraft.util.Hand hand,
	                                  float swingProgress, net.minecraft.item.ItemStack item,
	                                  float equipProgress, MatrixStack matrices,
	                                  net.minecraft.client.render.VertexConsumerProvider vcp, int light,
	                                  CallbackInfo ci) {
		PvpSkillConfig config = PvpSkillClient.config();
		if (config == null) return;

		Arm arm = hand == net.minecraft.util.Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
		boolean isMainSlot = hand == net.minecraft.util.Hand.MAIN_HAND;

		float ox = (isMainSlot ? config.mainHandOffsetX : config.offHandOffsetX) / 16.0f;
		float oy = (isMainSlot ? config.mainHandOffsetY : config.offHandOffsetY) / 16.0f;
		float oz = (isMainSlot ? config.mainHandOffsetZ : config.offHandOffsetZ) / 16.0f;
		if (ox == 0f && oy == 0f && oz == 0f) return;

		// X is mirrored for the off/left arm to keep "right = outward" intuitive.
		float signX = arm == Arm.LEFT ? -1f : 1f;
		matrices.translate(ox * signX, oy, oz);
	}
}
