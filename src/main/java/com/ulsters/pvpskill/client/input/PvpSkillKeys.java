package com.ulsters.pvpskill.client.input;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.client.screen.PvpSkillConfigScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public final class PvpSkillKeys {
    public static KeyBinding openConfig;
    public static KeyBinding quickSwap;
    public static KeyBinding sneakToggle;
    public static KeyBinding sprintToggle;
    private static boolean sprintToggled;
    private static boolean sneakToggled;

    private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(Identifier.of("pvpskill", "main"));

    public static void register() {
        openConfig = KeyBindingHelper.registerKeyBinding((KeyBinding)new KeyBinding("key.pvpskill.open_config", InputUtil.Type.KEYSYM, 89, CATEGORY));
        quickSwap = KeyBindingHelper.registerKeyBinding((KeyBinding)new KeyBinding("key.pvpskill.quick_swap", InputUtil.Type.KEYSYM, 82, CATEGORY));
        sneakToggle = KeyBindingHelper.registerKeyBinding((KeyBinding)new KeyBinding("key.pvpskill.sneak_toggle", InputUtil.Type.KEYSYM, InputUtil.UNKNOWN_KEY.getCode(), CATEGORY));
        sprintToggle = KeyBindingHelper.registerKeyBinding((KeyBinding)new KeyBinding("key.pvpskill.sprint_toggle", InputUtil.Type.KEYSYM, InputUtil.UNKNOWN_KEY.getCode(), CATEGORY));
        ClientTickEvents.END_CLIENT_TICK.register(PvpSkillKeys::tick);
    }

    private static void tick(MinecraftClient mc) {
        if (mc.player == null) {
            return;
        }
        while (openConfig.wasPressed()) {
            mc.setScreen((Screen)new PvpSkillConfigScreen(mc.currentScreen));
        }
        PvpSkillConfig cfg = PvpSkillClient.config();
        if (cfg == null) {
            return;
        }
        while (quickSwap.wasPressed()) {
            int slot = Math.max(0, Math.min(8, cfg.quickSwapSlot - 1));
            if (slot == mc.player.getInventory().getSelectedSlot()) continue;
            int prev = mc.player.getInventory().getSelectedSlot();
            mc.player.getInventory().setSelectedSlot(slot);
            mc.player.sendMessage(Text.literal(("\u00bb slot " + (slot + 1) + " (was " + (prev + 1) + ")")), true);
        }
        while (sneakToggle.wasPressed()) {
            sneakToggled = !sneakToggled;
        }
        while (sprintToggle.wasPressed()) {
            sprintToggled = !sprintToggled;
        }
    }

    public static boolean isSneakToggled() {
        return sneakToggled;
    }

    public static boolean isSprintToggled() {
        return sprintToggled;
    }

    public static void setSneakToggled(boolean v) {
        sneakToggled = v;
    }

    public static void setSprintToggled(boolean v) {
        sprintToggled = v;
    }
}

