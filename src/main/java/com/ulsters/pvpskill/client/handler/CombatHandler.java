package com.ulsters.pvpskill.client.handler;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.state.CombatState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class CombatHandler {
    private CombatHandler() {
    }

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, target, hitResult) -> {
            Vec3d vec3d;
            if (!world.isClient()) {
                return ActionResult.PASS;
            }
            if (!(target instanceof LivingEntity)) {
                return ActionResult.PASS;
            }
            CombatState combat = PvpSkillClient.combat();
            if (combat == null) {
                return ActionResult.PASS;
            }
            Vec3d eye = player.getEyePos();
            if (hitResult instanceof EntityHitResult) {
                EntityHitResult eh = hitResult;
                vec3d = eh.getPos();
            } else {
                vec3d = target.getEntityPos();
            }
            Vec3d hit = vec3d;
            double reach = eye.distanceTo(hit);
            combat.recordHit(target.getUuid(), reach);
            return ActionResult.PASS;
        });
    }
}

