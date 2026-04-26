package com.ulsters.pvpskill.client.mixin;

import com.ulsters.pvpskill.client.ClientTierState;
import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.data.Profile;
import com.ulsters.pvpskill.data.TierRank;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {
    @Inject(method = "method_1918", at = @At("RETURN"), cancellable=true)
    private void pvpskill$prependTier(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        PvpSkillConfig config = PvpSkillClient.config();
        if (config == null || !config.showTabListBadges) {
            return;
        }
        if (entry == null || entry.getProfile() == null) {
            return;
        }
        String name = entry.getProfile().getName();
        if (name == null) {
            return;
        }
        ClientTierState state = PvpSkillClient.state();
        state.requestByUuid(entry.getProfile().getId());
        Optional<Profile> profile = state.peekByUuid(entry.getProfile().getId());
        if (profile.isEmpty()) {
            profile = state.peekByName(name);
        }
        if (profile.isEmpty()) {
            return;
        }
        Optional<TierRank> rank = profile.get().rankingFor(config.displayGamemode);
        if (rank.isEmpty()) {
            return;
        }
        MutableText badge = Text.literal("[").append(rank.get().asText()).append("] ");
        Text original = cir.getReturnValue();
        cir.setReturnValue(badge.append(original));
    }
}

