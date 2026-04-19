package com.ulsters.pvpskill.client.mixin;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.data.Profile;
import com.ulsters.pvpskill.data.TierRank;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Prepends a tier badge (e.g. {@code [HT2] }) to each player's entry in the tab list,
 * based on the gamemode selected in the mod config. Also fires off an async fetch
 * for players we haven't seen yet so their badges appear on next render.
 */
@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {

	@Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
	private void pvpskill$prependTier(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
		PvpSkillConfig config = PvpSkillClient.config();
		if (config == null || !config.showTabListBadges) return;
		if (entry == null || entry.getProfile() == null) return;

		String name = entry.getProfile().getName();
		if (name == null) return;

		var state = PvpSkillClient.state();
		state.requestByUuid(entry.getProfile().getId());

		Optional<Profile> profile = state.peekByUuid(entry.getProfile().getId());
		if (profile.isEmpty()) profile = state.peekByName(name);
		if (profile.isEmpty()) return;

		Optional<TierRank> rank = profile.get().rankingFor(config.displayGamemode);
		if (rank.isEmpty()) return;

		MutableText badge = Text.literal("[").append(rank.get().asText()).append("] ");
		Text original = cir.getReturnValue();
		cir.setReturnValue(badge.append(original));
	}
}
