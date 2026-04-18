package com.ulsters.pvpskill.client.mixin;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Extends (or caps) the distance at which already-tracked entities are rendered.
 * <p>
 * Runs on the client only. Given the user-configured chunk radius:
 * <ul>
 *   <li>If the entity is within that radius, we force {@code shouldRender} to return {@code true}
 *       so the vanilla distance falloff (based on entity size) doesn't cull players at long range.</li>
 *   <li>If the entity is beyond the hard cap ({@value PvpSkillConfig#ENTITY_DISTANCE_HARD_CAP_CHUNKS} chunks),
 *       we force {@code false} to protect users from themselves.</li>
 * </ul>
 * Note: we cannot render entities the server hasn't sent us; this only widens the client-side render test.
 */
@Mixin(Entity.class)
public abstract class EntityDistanceMixin {

	@Inject(method = "shouldRender(DDD)Z", at = @At("HEAD"), cancellable = true)
	private void pvpskill$extendRenderDistance(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
		PvpSkillConfig config = PvpSkillClient.config();
		if (config == null || !config.isEntityDistanceOverrideActive()) return;

		Entity self = (Entity) (Object) this;
		double distSq = self.squaredDistanceTo(x, y, z);
		double hardCull = config.hardCullDistanceBlocks();
		if (distSq > hardCull * hardCull) {
			cir.setReturnValue(Boolean.FALSE);
			return;
		}
		if (distSq <= config.entityRenderDistanceSquaredBlocks()) {
			cir.setReturnValue(Boolean.TRUE);
		}
	}
}
