package com.ulsters.pvpskill.client.hud;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.client.state.CombatState;
import java.util.Collection;
import java.util.Objects;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffectUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

@Environment(EnvType.CLIENT)
public final class HudOverlays
implements HudRenderCallback {
    private final CombatState combat;

    public HudOverlays(CombatState combat) {
        this.combat = combat;
    }

    public void onHudRender(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.options.hudHidden || mc.player == null) {
            return;
        }
        if (mc.getDebugHud() != null && mc.getDebugHud().shouldShowDebugHud()) {
            return;
        }
        PvpSkillConfig cfg = PvpSkillClient.config();
        if (cfg == null) {
            return;
        }
        ClientPlayerEntity p = mc.player;
        this.drawCps(ctx, mc, cfg);
        this.drawPing(ctx, mc, cfg);
        this.drawCoords(ctx, mc, cfg, p);
        this.drawReach(ctx, mc, cfg);
        this.drawCombo(ctx, mc, cfg);
        this.drawArmor(ctx, mc, cfg, p);
        this.drawPotions(ctx, mc, cfg, p);
        this.drawKeystrokes(ctx, mc, cfg);
        this.drawHitMarker(ctx, mc, cfg);
    }

    private void drawCps(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg) {
        if (!cfg.cpsHud.enabled) {
            return;
        }
        MutableText t = Text.literal("CPS ").formatted(Formatting.GRAY).copy().append(Text.literal((this.combat.leftCps() + " L")).formatted(Formatting.AQUA)).append(Text.literal(" / ").formatted(Formatting.DARK_GRAY)).append(Text.literal((this.combat.rightCps() + " R")).formatted(Formatting.AQUA));
        this.drawAt(ctx, mc, t, cfg.cpsHud);
    }

    private void drawPing(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg) {
        int ping;
        if (!cfg.pingHud.enabled) {
            return;
        }
        PlayerListEntry self = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        int n = ping = self == null ? -1 : self.getLatency();
        Formatting color = ping < 0 ? Formatting.DARK_GRAY : (ping < 80 ? Formatting.GREEN : (ping < 200 ? Formatting.YELLOW : Formatting.RED));
        MutableText t = Text.literal("Ping ").formatted(Formatting.GRAY).copy().append(Text.literal((ping < 0 ? "\u2014" : ping + "ms")).formatted(color));
        this.drawAt(ctx, mc, t, cfg.pingHud);
    }

    private void drawCoords(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg, ClientPlayerEntity p) {
        if (!cfg.coordsHud.enabled) {
            return;
        }
        MutableText t = Text.literal(String.format("XYZ %.0f %.0f %.0f", p.getX(), p.getY(), p.getZ())).formatted(Formatting.GRAY);
        this.drawAt(ctx, mc, t, cfg.coordsHud);
    }

    private void drawReach(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg) {
        if (!cfg.reachHud.enabled) {
            return;
        }
        double r = this.combat.lastReach();
        if (r < 0.0) {
            return;
        }
        MutableText t = Text.literal("Reach ").formatted(Formatting.GRAY).copy().append(Text.literal(String.format("%.2fb", r)).formatted(Formatting.GOLD));
        this.drawAt(ctx, mc, t, cfg.reachHud);
    }

    private void drawCombo(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg) {
        if (!cfg.comboHud.enabled) {
            return;
        }
        int c = this.combat.combo();
        if (c < 2) {
            return;
        }
        MutableText t = Text.literal((c + " combo")).formatted(new Formatting[]{c >= 10 ? Formatting.RED : (c >= 5 ? Formatting.GOLD : Formatting.YELLOW), Formatting.BOLD});
        this.drawAt(ctx, mc, t, cfg.comboHud);
    }

    private void drawArmor(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg, ClientPlayerEntity p) {
        if (!cfg.armorHud.enabled) {
            return;
        }
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        int x = cfg.armorHud.x;
        int y = cfg.armorHud.y;
        if (x == -1 && y == -1) {
            x = sw / 2 - 91 - 72 - 2;
            y = sh - 49;
        } else {
            x = this.resolveX(x, sw, 72);
            y = this.resolveY(y, sh, 18);
        }
        EquipmentSlot[] armorSlots = new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        for (int i = 3; i >= 0; --i) {
            ItemStack stack = p.getEquippedStack(armorSlots[i]);
            int sx = x + (3 - i) * 18;
            ctx.drawItem(stack, sx, y);
            ctx.drawStackOverlay(mc.textRenderer, stack, sx, y);
        }
    }

    private void drawPotions(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg, ClientPlayerEntity p) {
        if (!cfg.potionHud.enabled) {
            return;
        }
        Collection<StatusEffectInstance> effects = p.getStatusEffects();
        if (effects.isEmpty()) {
            return;
        }
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        int x = this.resolveX(cfg.potionHud.x, sw, 80);
        int y = this.resolveY(cfg.potionHud.y, sh, effects.size() * 12);
        int row = 0;
        for (StatusEffectInstance e : effects) {
            String name = ((StatusEffect)e.getEffectType().value()).getName().getString();
            int amp = e.getAmplifier();
            String dur = StatusEffectUtil.getDurationText((StatusEffectInstance)e, (float)1.0f, (float)(mc.world == null ? 20.0f : mc.world.getTickManager().getTickRate())).getString();
            MutableText t = Text.literal((name + (amp > 0 ? " " + (amp + 1) : "") + " \u00b7 " + dur)).formatted(((StatusEffect)e.getEffectType().value()).isBeneficial() ? Formatting.GREEN : Formatting.RED);
            ctx.drawTextWithShadow(mc.textRenderer, t, x, y + row * 11, -1);
            ++row;
        }
    }

    private void drawKeystrokes(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg) {
        if (!cfg.keystrokesHud.enabled) {
            return;
        }
        GameOptions opts = mc.options;
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        int blockSize = 18;
        int totalW = blockSize * 3 + 4;
        int totalH = blockSize * 2 + blockSize + 4 + blockSize + 4;
        int baseX = this.resolveX(cfg.keystrokesHud.x, sw, totalW);
        int baseY = this.resolveY(cfg.keystrokesHud.y, sh, totalH);
        this.drawKey(ctx, mc, "W", opts.forwardKey, baseX + blockSize + 2, baseY);
        this.drawKey(ctx, mc, "A", opts.leftKey, baseX, baseY + blockSize + 2);
        this.drawKey(ctx, mc, "S", opts.backKey, baseX + blockSize + 2, baseY + blockSize + 2);
        this.drawKey(ctx, mc, "D", opts.rightKey, baseX + (blockSize + 2) * 2, baseY + blockSize + 2);
        int spcY = baseY + (blockSize + 2) * 2;
        this.drawKeyWide(ctx, mc, "SPACE", opts.jumpKey, baseX, spcY, blockSize * 3 + 4);
        int shY = spcY + blockSize + 2;
        this.drawKeyWide(ctx, mc, "SHIFT", opts.sneakKey, baseX, shY, blockSize * 3 + 4);
        int m12Y = shY + blockSize + 2;
        this.drawKey(ctx, mc, "M1", opts.attackKey, baseX, m12Y);
        this.drawKey(ctx, mc, "M2", opts.useKey, baseX + (blockSize + 2) * 2, m12Y);
    }

    private void drawKey(DrawContext ctx, MinecraftClient mc, String label, KeyBinding key, int x, int y) {
        this.drawKeyWide(ctx, mc, label, key, x, y, 18);
    }

    private void drawKeyWide(DrawContext ctx, MinecraftClient mc, String label, KeyBinding key, int x, int y, int w) {
        boolean down = key.isPressed();
        int bg = down ? -1056964609 : Integer.MIN_VALUE;
        int fg = down ? -16777216 : -1;
        ctx.fill(x, y, x + w, y + 18, bg);
        int tw = mc.textRenderer.getWidth(label);
        ctx.drawTextWithShadow(mc.textRenderer, label, x + (w - tw) / 2, y + 5, fg);
    }

    private void drawHitMarker(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg) {
        if (!cfg.hitMarker || !this.combat.shouldDrawHitMarker()) {
            return;
        }
        int cx = mc.getWindow().getScaledWidth() / 2;
        int cy = mc.getWindow().getScaledHeight() / 2;
        int color = cfg.hitMarkerColor;
        for (int i = 2; i <= 6; ++i) {
            ctx.fill(cx - i - 1, cy - i, cx - i, cy - i + 1, color);
            ctx.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, color);
            ctx.fill(cx - i - 1, cy + i, cx - i, cy + i + 1, color);
            ctx.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, color);
        }
    }

    private void drawAt(DrawContext ctx, MinecraftClient mc, Text text, PvpSkillConfig.HudPos pos) {
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        int tw = mc.textRenderer.getWidth((StringVisitable)text);
        int x = this.resolveX(pos.x, sw, tw);
        int n = pos.y;
        Objects.requireNonNull(mc.textRenderer);
        int y = this.resolveY(n, sh, 9);
        ctx.drawTextWithShadow(mc.textRenderer, text, x, y, -1);
    }

    private int resolveX(int x, int screenW, int contentW) {
        if (x == -1) {
            return (screenW - contentW) / 2;
        }
        if (x == -2) {
            return screenW - contentW - 4;
        }
        return x;
    }

    private int resolveY(int y, int screenH, int contentH) {
        if (y == -1) {
            return (screenH - contentH) / 2;
        }
        if (y == -2) {
            return screenH - contentH - 4;
        }
        return y;
    }
}

