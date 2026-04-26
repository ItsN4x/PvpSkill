package com.ulsters.pvpskill.client.mixin;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.state.CombatState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(Mouse.class)
public abstract class MouseMixin {
    @Inject(method = "method_1601", at = @At("HEAD"))
    private void pvpskill$trackClicks(long window, int button, int action, int mods, CallbackInfo ci) {
        if (action != 1) {
            return;
        }
        CombatState combat = PvpSkillClient.combat();
        if (combat == null) {
            return;
        }
        if (button == 0) {
            combat.onLeftClick();
        } else if (button == 1) {
            combat.onRightClick();
        }
    }
}

