package com.ulsters.pvpskill.data;

import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * A player's ranking in a single gamemode.
 *
 * @param tier      1..5 (lower = better)
 * @param pos       0 = High tier (HT), 1 = Low tier (LT)
 * @param peakTier  highest ever tier, or -1 if unknown
 * @param peakPos   position associated with peak tier, or -1 if unknown
 * @param attained  unix seconds, or 0 if unknown
 * @param retired   whether the ranking is retired (display peak if true)
 */
public record TierRank(int tier, int pos, int peakTier, int peakPos, long attained, boolean retired) {
	public String shortLabel() {
		return (pos == 0 ? "HT" : "LT") + tier;
	}

	public String peakLabel() {
		if (peakTier <= 0) return shortLabel();
		return (peakPos == 0 ? "HT" : "LT") + peakTier;
	}

	/** The label to show — peak if retired, else current. */
	public String displayLabel() {
		return retired ? peakLabel() : shortLabel();
	}

	public Formatting color() {
		int t = retired ? (peakTier > 0 ? peakTier : tier) : tier;
		return switch (t) {
			case 1 -> Formatting.GOLD;
			case 2 -> Formatting.LIGHT_PURPLE;
			case 3 -> Formatting.AQUA;
			case 4 -> Formatting.GREEN;
			case 5 -> Formatting.GRAY;
			default -> Formatting.WHITE;
		};
	}

	public MutableText asText() {
		MutableText t = Text.literal(displayLabel()).formatted(color());
		if (retired) t.formatted(Formatting.ITALIC);
		return t;
	}
}
