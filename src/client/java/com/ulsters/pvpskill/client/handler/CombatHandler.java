package com.ulsters.pvpskill.client.handler;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.state.CombatState;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;

/**
 * Wires Fabric's {@link AttackEntityCallback} into the {@link CombatState} tracker so that
 * combo / reach / hit-marker info is updated whenever the local player attacks an entity.
 *
 * <p>The callback returns {@link ActionResult#PASS} so we never cancel vanilla attack handling.
 */
public final class CombatHandler {
	private CombatHandler() {}

	public static void register() {
		AttackEntityCallback.EVENT.register((player, world, hand, target, hitResult) -> {
			if (!world.isClient) return ActionResult.PASS;
			if (!(target instanceof LivingEntity)) return ActionResult.PASS;

			CombatState combat = PvpSkillClient.combat();
			if (combat == null) return ActionResult.PASS;

			Vec3d eye = player.getEyePos();
			Vec3d hit = hitResult instanceof EntityHitResult eh ? eh.getPos() : target.getPos();
			double reach = eye.distanceTo(hit);
			combat.recordHit(target.getUuid(), reach);
			return ActionResult.PASS;
		});
	}
}
