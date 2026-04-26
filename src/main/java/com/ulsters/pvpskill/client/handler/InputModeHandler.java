package com.ulsters.pvpskill.client.handler;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.client.input.PvpSkillKeys;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;

@Environment(EnvType.CLIENT)
public final class InputModeHandler {
    private InputModeHandler() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(InputModeHandler::tick);
    }

    private static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.currentScreen != null) {
            return;
        }
        PvpSkillConfig cfg = PvpSkillClient.config();
        if (cfg == null) {
            return;
        }
        GameOptions opts = mc.options;
        KeyBinding sprintKey = opts.sprintKey;
        KeyBinding sneakKey = opts.sneakKey;
        boolean wantSprint = switch (cfg.sprintMode) {
            case ALWAYS -> mc.player.input.movementForward > 0.0f && !mc.player.isSneaking();
            case TOGGLE -> PvpSkillKeys.isSprintToggled();
            case VANILLA -> false;
        };
        if (wantSprint && !sprintKey.isPressed()) {
            sprintKey.setPressed(true);
        }
        boolean wantSneak = cfg.sneakMode == PvpSkillConfig.SneakMode.TOGGLE && PvpSkillKeys.isSneakToggled();
        if (wantSneak && !sneakKey.isPressed()) {
            sneakKey.setPressed(true);
        }
        if (cfg.sprintMode != PvpSkillConfig.SprintMode.TOGGLE && PvpSkillKeys.isSprintToggled()) {
            PvpSkillKeys.setSprintToggled(false);
        }
        if (cfg.sneakMode != PvpSkillConfig.SneakMode.TOGGLE && PvpSkillKeys.isSneakToggled()) {
            PvpSkillKeys.setSneakToggled(false);
        }
    }
}

