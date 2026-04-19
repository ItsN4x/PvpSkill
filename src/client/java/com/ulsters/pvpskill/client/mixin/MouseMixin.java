package com.ulsters.pvpskill.client.mixin;

import com.ulsters.pvpskill.client.PvpSkillClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.lwjgl.glfw.GLFW;

/**
 * Records left/right mouse-button presses so the CPS HUD overlay can compute
 * a 1-second sliding-window click rate. Only counts press (DOWN) events.
 */
@Mixin(Mouse.class)
public abstract class MouseMixin {

	@Inject(method = "onMouseButton", at = @At("HEAD"))
	private void pvpskill$trackClicks(long window, int button, int action, int mods, CallbackInfo ci) {
		if (action != GLFW.GLFW_PRESS) return;
		var combat = PvpSkillClient.combat();
		if (combat == null) return;
		if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) combat.onLeftClick();
		else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) combat.onRightClick();
	}
}
