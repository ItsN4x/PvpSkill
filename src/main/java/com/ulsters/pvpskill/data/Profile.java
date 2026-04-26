package com.ulsters.pvpskill.data;

import com.ulsters.pvpskill.data.Gamemode;
import com.ulsters.pvpskill.data.TierRank;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public record Profile(UUID uuid, String name, String region, int points, long overall, Map<String, TierRank> rankings) {
    public Optional<TierRank> rankingFor(Gamemode gamemode) {
        return Optional.ofNullable(this.rankings.get(gamemode.slug()));
    }
}

