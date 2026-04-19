package com.ulsters.pvpskill.client.hud;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.client.input.PvpSkillKeys;
import com.ulsters.pvpskill.client.state.CombatState;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffectUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/**
 * Aggregates every HUD overlay this mod renders. Registered as a single {@link HudRenderCallback}
 * so all the small badges share one render pass and their layout helpers stay together.
 *
 * <p>Coordinate convention for {@link PvpSkillConfig.HudPos}:
 * <ul>
 *   <li>{@code x >= 0}: pixels from the left edge</li>
 *   <li>{@code x = -1}: horizontally centered</li>
 *   <li>{@code x = -2}: pixels from the right edge ({@code -y}-style)</li>
 * </ul>
 * Same convention for {@code y}.
 */
public final class HudOverlays implements HudRenderCallback {
	private final CombatState combat;

	public HudOverlays(CombatState combat) {
		this.combat = combat;
	}

	@Override
	public void onHudRender(DrawContext ctx, RenderTickCounter tick) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc == null || mc.options.hudHidden || mc.player == null) return;
		if (mc.getDebugHud() != null && mc.getDebugHud().shouldShowDebugHud()) return;

		PvpSkillConfig cfg = PvpSkillClient.config();
		if (cfg == null) return;
		ClientPlayerEntity p = mc.player;

		drawCps(ctx, mc, cfg);
		drawPing(ctx, mc, cfg);
		drawCoords(ctx, mc, cfg, p);
		drawReach(ctx, mc, cfg);
		drawCombo(ctx, mc, cfg);
		drawArmor(ctx, mc, cfg, p);
		drawPotions(ctx, mc, cfg, p);
		drawKeystrokes(ctx, mc, cfg);
		drawHitMarker(ctx, mc, cfg);
	}

	// ───────── individual draws ─────────

	private void drawCps(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg) {
		if (!cfg.cpsHud.enabled) return;
		Text t = Text.literal("CPS ").formatted(Formatting.GRAY)
			.copy().append(Text.literal(combat.leftCps() + " L").formatted(Formatting.AQUA))
			.append(Text.literal(" / ").formatted(Formatting.DARK_GRAY))
			.append(Text.literal(combat.rightCps() + " R").formatted(Formatting.AQUA));
		drawAt(ctx, mc, t, cfg.cpsHud);
	}

	private void drawPing(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg) {
		if (!cfg.pingHud.enabled) return;
		PlayerListEntry self = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
		int ping = self == null ? -1 : self.getLatency();
		Formatting color = ping < 0 ? Formatting.DARK_GRAY
			: ping < 80 ? Formatting.GREEN
			: ping < 200 ? Formatting.YELLOW
			: Formatting.RED;
		Text t = Text.literal("Ping ").formatted(Formatting.GRAY)
			.copy().append(Text.literal((ping < 0 ? "—" : ping + "ms")).formatted(color));
		drawAt(ctx, mc, t, cfg.pingHud);
	}

	private void drawCoords(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg, ClientPlayerEntity p) {
		if (!cfg.coordsHud.enabled) return;
		Text t = Text.literal(String.format("XYZ %.0f %.0f %.0f", p.getX(), p.getY(), p.getZ())).formatted(Formatting.GRAY);
		drawAt(ctx, mc, t, cfg.coordsHud);
	}

	private void drawReach(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg) {
		if (!cfg.reachHud.enabled) return;
		double r = combat.lastReach();
		if (r < 0) return;
		Text t = Text.literal("Reach ").formatted(Formatting.GRAY)
			.copy().append(Text.literal(String.format("%.2fb", r)).formatted(Formatting.GOLD));
		drawAt(ctx, mc, t, cfg.reachHud);
	}

	private void drawCombo(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg) {
		if (!cfg.comboHud.enabled) return;
		int c = combat.combo();
		if (c < 2) return;
		Text t = Text.literal(c + " combo").formatted(c >= 10 ? Formatting.RED : c >= 5 ? Formatting.GOLD : Formatting.YELLOW, Formatting.BOLD);
		drawAt(ctx, mc, t, cfg.comboHud);
	}

	private void drawArmor(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg, ClientPlayerEntity p) {
		if (!cfg.armorHud.enabled) return;
		// Iterate armor slots in display order: helmet, chestplate, leggings, boots
		int sw = mc.getWindow().getScaledWidth();
		int sh = mc.getWindow().getScaledHeight();
		int x = cfg.armorHud.x;
		int y = cfg.armorHud.y;
		if (x == -1 && y == -1) {
			// Default: above hotbar, to the left of hearts
			x = sw / 2 - 91 - 18 * 4 - 2;
			y = sh - 49;
		} else {
			x = resolveX(x, sw, 18 * 4);
			y = resolveY(y, sh, 18);
		}

		var inv = p.getInventory().armor;
		for (int i = 3; i >= 0; i--) {
			ItemStack stack = inv.get(i);
			int sx = x + (3 - i) * 18;
			ctx.drawItem(stack, sx, y);
			ctx.drawItemInSlot(mc.textRenderer, stack, sx, y);
		}
	}

	private void drawPotions(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg, ClientPlayerEntity p) {
		if (!cfg.potionHud.enabled) return;
		var effects = p.getStatusEffects();
		if (effects.isEmpty()) return;

		int sw = mc.getWindow().getScaledWidth();
		int sh = mc.getWindow().getScaledHeight();
		int x = resolveX(cfg.potionHud.x, sw, 80);
		int y = resolveY(cfg.potionHud.y, sh, effects.size() * 12);

		int row = 0;
		for (StatusEffectInstance e : effects) {
			String name = e.getEffectType().value().getName().getString();
			int amp = e.getAmplifier();
			String dur = StatusEffectUtil.getDurationText(e, 1.0f, mc.world == null ? 20f : mc.world.getTickManager().getTickRate()).getString();
			Text t = Text.literal(name + (amp > 0 ? " " + (amp + 1) : "") + " · " + dur)
				.formatted(e.getEffectType().value().isBeneficial() ? Formatting.GREEN : Formatting.RED);
			ctx.drawTextWithShadow(mc.textRenderer, t, x, y + row * 11, 0xFFFFFFFF);
			row++;
		}
	}

	private void drawKeystrokes(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg) {
		if (!cfg.keystrokesHud.enabled) return;

		GameOptions opts = mc.options;
		int sw = mc.getWindow().getScaledWidth();
		int sh = mc.getWindow().getScaledHeight();
		int blockSize = 18;
		int totalW = blockSize * 3 + 4;
		int totalH = blockSize * 2 + blockSize + 4 + blockSize + 4; // rows: W / ASD / SPC / Sh / M1M2 — approx

		int baseX = resolveX(cfg.keystrokesHud.x, sw, totalW);
		int baseY = resolveY(cfg.keystrokesHud.y, sh, totalH);

		drawKey(ctx, mc, "W", opts.forwardKey, baseX + blockSize + 2, baseY);
		drawKey(ctx, mc, "A", opts.leftKey,    baseX,                  baseY + blockSize + 2);
		drawKey(ctx, mc, "S", opts.backKey,    baseX + blockSize + 2,  baseY + blockSize + 2);
		drawKey(ctx, mc, "D", opts.rightKey,   baseX + (blockSize + 2) * 2, baseY + blockSize + 2);

		int spcY = baseY + (blockSize + 2) * 2;
		drawKeyWide(ctx, mc, "SPACE", opts.jumpKey, baseX, spcY, blockSize * 3 + 4);
		int shY = spcY + blockSize + 2;
		drawKeyWide(ctx, mc, "SHIFT", opts.sneakKey, baseX, shY, blockSize * 3 + 4);

		int m12Y = shY + blockSize + 2;
		drawKey(ctx, mc, "M1", opts.attackKey,  baseX,                       m12Y);
		drawKey(ctx, mc, "M2", opts.useKey,     baseX + (blockSize + 2) * 2, m12Y);
	}

	private void drawKey(DrawContext ctx, MinecraftClient mc, String label, KeyBinding key, int x, int y) {
		drawKeyWide(ctx, mc, label, key, x, y, 18);
	}

	private void drawKeyWide(DrawContext ctx, MinecraftClient mc, String label, KeyBinding key, int x, int y, int w) {
		boolean down = key.isPressed();
		int bg = down ? 0xC0FFFFFF : 0x80000000;
		int fg = down ? 0xFF000000 : 0xFFFFFFFF;
		ctx.fill(x, y, x + w, y + 18, bg);
		int tw = mc.textRenderer.getWidth(label);
		ctx.drawTextWithShadow(mc.textRenderer, label, x + (w - tw) / 2, y + 5, fg);
	}

	private void drawHitMarker(DrawContext ctx, MinecraftClient mc, PvpSkillConfig cfg) {
		if (!cfg.hitMarker || !combat.shouldDrawHitMarker()) return;
		int cx = mc.getWindow().getScaledWidth() / 2;
		int cy = mc.getWindow().getScaledHeight() / 2;
		int color = cfg.hitMarkerColor;
		// Simple X-shaped hit marker
		for (int i = 2; i <= 6; i++) {
			ctx.fill(cx - i - 1, cy - i, cx - i, cy - i + 1, color);
			ctx.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, color);
			ctx.fill(cx - i - 1, cy + i, cx - i, cy + i + 1, color);
			ctx.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, color);
		}
	}

	// ───────── helpers ─────────

	private void drawAt(DrawContext ctx, MinecraftClient mc, Text text, PvpSkillConfig.HudPos pos) {
		int sw = mc.getWindow().getScaledWidth();
		int sh = mc.getWindow().getScaledHeight();
		int tw = mc.textRenderer.getWidth(text);
		int x = resolveX(pos.x, sw, tw);
		int y = resolveY(pos.y, sh, mc.textRenderer.fontHeight);
		ctx.drawTextWithShadow(mc.textRenderer, text, x, y, 0xFFFFFFFF);
	}

	private int resolveX(int x, int screenW, int contentW) {
		if (x == -1) return (screenW - contentW) / 2;
		if (x == -2) return screenW - contentW - 4;
		return x;
	}

	private int resolveY(int y, int screenH, int contentH) {
		if (y == -1) return (screenH - contentH) / 2;
		if (y == -2) return screenH - contentH - 4;
		return y;
	}
}
