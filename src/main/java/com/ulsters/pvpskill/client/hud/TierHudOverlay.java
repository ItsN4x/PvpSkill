package com.ulsters.pvpskill.client.hud;

import com.ulsters.pvpskill.client.ClientTierState;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.data.Profile;
import com.ulsters.pvpskill.data.TierRank;
import java.util.Objects;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.MutableText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

@Environment(EnvType.CLIENT)
public final class TierHudOverlay
implements HudRenderCallback {
    private final ClientTierState state;
    private final PvpSkillConfig config;

    public TierHudOverlay(ClientTierState state, PvpSkillConfig config) {
        this.state = state;
        this.config = config;
    }

    public void onHudRender(DrawContext drawContext, RenderTickCounter tickCounter) {
        if (!this.config.showOwnHudBadge) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.options.hudHidden) {
            return;
        }
        if (mc.getDebugHud() != null && mc.getDebugHud().shouldShowDebugHud()) {
            return;
        }
        Optional<Profile> own = this.state.ownProfile();
        if (own.isEmpty()) {
            return;
        }
        Optional<TierRank> rank = own.get().rankingFor(this.config.displayGamemode);
        MutableText label = Text.literal((this.config.displayGamemode.displayName() + ": ")).formatted(Formatting.GRAY);
        if (rank.isPresent()) {
            label.append(rank.get().asText());
        } else {
            label.append(Text.literal("\u2014").formatted(Formatting.DARK_GRAY));
        }
        int textW = mc.textRenderer.getWidth((StringVisitable)label);
        int x = this.config.hudX;
        int y = this.config.hudY;
        Objects.requireNonNull(mc.textRenderer);
        drawContext.fill(x - 2, y - 2, x + textW + 2, y + 9 + 2, Integer.MIN_VALUE);
        drawContext.drawTextWithShadow(mc.textRenderer, label, x, y, -1);
    }
}

