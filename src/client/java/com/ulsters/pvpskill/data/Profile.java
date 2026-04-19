package com.ulsters.pvpskill.data;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * A player's full mctiers.com profile.
 * {@code rankings} maps {@link Gamemode#slug()} to the player's {@link TierRank} in that gamemode.
 * A gamemode will be absent from the map if the player has not been tested in it.
 */
public record Profile(
	UUID uuid,
	String name,
	String region,
	int points,
	long overall,
	Map<String, TierRank> rankings
) {
	public Optional<TierRank> rankingFor(Gamemode gamemode) {
		return Optional.ofNullable(rankings.get(gamemode.slug()));
	}
}
