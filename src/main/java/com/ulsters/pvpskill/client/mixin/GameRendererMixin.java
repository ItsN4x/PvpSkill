package com.ulsters.pvpskill.client.mixin;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable=true)
    private void pvpskill$cancelHurtTilt(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        PvpSkillConfig cfg = PvpSkillClient.config();
        if (cfg != null && cfg.noHurtCamera) {
            ci.cancel();
        }
    }
}

