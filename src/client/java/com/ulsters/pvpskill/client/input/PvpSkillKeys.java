package com.ulsters.pvpskill.client.input;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.client.screen.PvpSkillConfigScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Registers and handles PvpSkill keybinds:
 * <ul>
 *   <li>Open config screen ({@code Y} by default)</li>
 *   <li>Quick-swap hotbar slot ({@code R} by default)</li>
 *   <li>Sneak toggle ({@code unbound} — only used when sneak mode = TOGGLE)</li>
 *   <li>Sprint toggle ({@code unbound} — only used when sprint mode = TOGGLE)</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class PvpSkillKeys {
	public static KeyBinding openConfig;
	public static KeyBinding quickSwap;
	public static KeyBinding sneakToggle;
	public static KeyBinding sprintToggle;

	private static boolean sprintToggled;
	private static boolean sneakToggled;

	public static void register() {
		openConfig = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.pvpskill.open_config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Y, "category.pvpskill"));
		quickSwap = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.pvpskill.quick_swap", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.pvpskill"));
		sneakToggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.pvpskill.sneak_toggle", InputUtil.Type.KEYSYM, InputUtil.UNKNOWN_KEY.getCode(), "category.pvpskill"));
		sprintToggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.pvpskill.sprint_toggle", InputUtil.Type.KEYSYM, InputUtil.UNKNOWN_KEY.getCode(), "category.pvpskill"));

		ClientTickEvents.END_CLIENT_TICK.register(PvpSkillKeys::tick);
	}

	private static void tick(MinecraftClient mc) {
		if (mc.player == null) return;

		while (openConfig.wasPressed()) {
			mc.setScreen(new PvpSkillConfigScreen(mc.currentScreen));
		}

		PvpSkillConfig cfg = PvpSkillClient.config();
		if (cfg == null) return;

		while (quickSwap.wasPressed()) {
			int slot = Math.max(0, Math.min(8, cfg.quickSwapSlot - 1));
			if (slot != mc.player.getInventory().selectedSlot) {
				int prev = mc.player.getInventory().selectedSlot;
				mc.player.getInventory().selectedSlot = slot;
				mc.player.sendMessage(Text.literal("» slot " + (slot + 1) + " (was " + (prev + 1) + ")"), true);
			}
		}

		while (sneakToggle.wasPressed()) {
			sneakToggled = !sneakToggled;
		}
		while (sprintToggle.wasPressed()) {
			sprintToggled = !sprintToggled;
		}
	}

	public static boolean isSneakToggled() { return sneakToggled; }
	public static boolean isSprintToggled() { return sprintToggled; }
	public static void setSneakToggled(boolean v) { sneakToggled = v; }
	public static void setSprintToggled(boolean v) { sprintToggled = v; }
}
