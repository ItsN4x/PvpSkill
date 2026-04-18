package com.ulsters.pvpskill.client.hud;

import com.ulsters.pvpskill.client.ClientTierState;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.data.Profile;
import com.ulsters.pvpskill.data.TierRank;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Optional;

/**
 * Top-left HUD widget that shows the local player's tier for the currently selected gamemode.
 * Hidden when no tier data is available or when the player is in a menu that already dims the HUD.
 */
public final class TierHudOverlay implements HudRenderCallback {
	private final ClientTierState state;
	private final PvpSkillConfig config;

	public TierHudOverlay(ClientTierState state, PvpSkillConfig config) {
		this.state = state;
		this.config = config;
	}

	@Override
	public void onHudRender(DrawContext drawContext, RenderTickCounter tickCounter) {
		if (!config.showOwnHudBadge) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc == null || mc.options.hudHidden) return;
		if (mc.getDebugHud() != null && mc.getDebugHud().shouldShowDebugHud()) return;

		Optional<Profile> own = state.ownProfile();
		if (own.isEmpty()) return;

		Optional<TierRank> rank = own.get().rankingFor(config.displayGamemode);

		MutableText label = Text.literal(config.displayGamemode.displayName() + ": ").formatted(Formatting.GRAY);
		if (rank.isPresent()) {
			label.append(rank.get().asText());
		} else {
			label.append(Text.literal("—").formatted(Formatting.DARK_GRAY));
		}

		int textW = mc.textRenderer.getWidth(label);
		int x = config.hudX;
		int y = config.hudY;
		drawContext.fill(x - 2, y - 2, x + textW + 2, y + mc.textRenderer.fontHeight + 2, 0x80000000);
		drawContext.drawTextWithShadow(mc.textRenderer, label, x, y, 0xFFFFFFFF);
	}
}
