package com.ulsters.pvpskill.data;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

@Environment(EnvType.CLIENT)
public record TierRank(int tier, int pos, int peakTier, int peakPos, long attained, boolean retired) {
    public String shortLabel() {
        return (this.pos == 0 ? "HT" : "LT") + this.tier;
    }

    public String peakLabel() {
        if (this.peakTier <= 0) {
            return this.shortLabel();
        }
        return (this.peakPos == 0 ? "HT" : "LT") + this.peakTier;
    }

    public String displayLabel() {
        return this.retired ? this.peakLabel() : this.shortLabel();
    }

    public Formatting color() {
        int t = this.retired ? (this.peakTier > 0 ? this.peakTier : this.tier) : this.tier;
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
        MutableText t = Text.literal(this.displayLabel()).formatted(this.color());
        if (this.retired) {
            t.formatted(Formatting.ITALIC);
        }
        return t;
    }
}

