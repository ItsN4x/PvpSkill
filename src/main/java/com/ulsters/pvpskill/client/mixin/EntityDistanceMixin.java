package com.ulsters.pvpskill.client.mixin;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(Entity.class)
public abstract class EntityDistanceMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable=true)
    private void pvpskill$extendRenderDistance(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        double hardCull;
        PvpSkillConfig config = PvpSkillClient.config();
        if (config == null || !config.isEntityDistanceOverrideActive()) {
            return;
        }
        Entity self = (Entity) (Object) this;
        double distSq = self.squaredDistanceTo(x, y, z);
        if (distSq > (hardCull = config.hardCullDistanceBlocks()) * hardCull) {
            cir.setReturnValue(Boolean.FALSE);
            return;
        }
        if (distSq <= config.entityRenderDistanceSquaredBlocks()) {
            cir.setReturnValue(Boolean.TRUE);
        }
    }
}

