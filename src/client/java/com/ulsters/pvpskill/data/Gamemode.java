package com.ulsters.pvpskill.data;

import java.util.Locale;
import java.util.Optional;

/**
 * The PvP gamemodes tracked by mctiers.com.
 * The {@code slug} matches the JSON key used by the mctiers.com API (e.g. {@code "sword"}, {@code "nethop"}).
 */
public enum Gamemode {
	SWORD("sword", "Sword"),
	CRYSTAL("crystal", "Crystal"),
	AXE("axe", "Axe"),
	MACE("mace", "Mace"),
	SMP("smp", "SMP"),
	UHC("uhc", "UHC"),
	POT("pot", "Pot"),
	NETHOP("nethop", "NethPot"),
	VANILLA("vanilla", "Vanilla");

	private final String slug;
	private final String displayName;

	Gamemode(String slug, String displayName) {
		this.slug = slug;
		this.displayName = displayName;
	}

	public String slug() {
		return slug;
	}

	public String displayName() {
		return displayName;
	}

	public static Optional<Gamemode> fromSlug(String slug) {
		String lower = slug.toLowerCase(Locale.ROOT);
		for (Gamemode g : values()) {
			if (g.slug.equals(lower)) return Optional.of(g);
		}
		return Optional.empty();
	}
}
