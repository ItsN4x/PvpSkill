package com.ulsters.pvpskill.data;

import java.util.Locale;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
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

    private Gamemode(String slug, String displayName) {
        this.slug = slug;
        this.displayName = displayName;
    }

    public String slug() {
        return this.slug;
    }

    public String displayName() {
        return this.displayName;
    }

    public static Optional<Gamemode> fromSlug(String slug) {
        String lower = slug.toLowerCase(Locale.ROOT);
        for (Gamemode g : Gamemode.values()) {
            if (!g.slug.equals(lower)) continue;
            return Optional.of(g);
        }
        return Optional.empty();
    }
}

