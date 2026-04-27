package com.ulsters.pvpskill.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.ulsters.pvpskill.PvpSkill;
import com.ulsters.pvpskill.data.Gamemode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;

@Environment(EnvType.CLIENT)
public final class PvpSkillConfig {
    public static final String DEFAULT_API_BASE_URL = "https://pvptiers.com/api";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final int ENTITY_DISTANCE_MIN_CHUNKS = 8;
    public static final int ENTITY_DISTANCE_SOFT_WARN_CHUNKS = 128;
    public static final int ENTITY_DISTANCE_HARD_CAP_CHUNKS = 256;
    public String apiBaseUrl = DEFAULT_API_BASE_URL;
    public Gamemode displayGamemode = Gamemode.SWORD;
    public boolean showTabListBadges = true;
    public boolean showOwnHudBadge = true;
    public int hudX = 4;
    public int hudY = 4;
    public int entityRenderDistanceChunks = 0;
    public float mainHandOffsetX = 0.0f;
    public float mainHandOffsetY = 0.0f;
    public float mainHandOffsetZ = 0.0f;
    public float offHandOffsetX = 0.0f;
    public float offHandOffsetY = 0.0f;
    public float offHandOffsetZ = 0.0f;
    public float mainHandScaleX = 1.0f;
    public float mainHandScaleY = 1.0f;
    public float mainHandScaleZ = 1.0f;
    public float offHandScaleX = 1.0f;
    public float offHandScaleY = 1.0f;
    public float offHandScaleZ = 1.0f;
    public float mainHandRotX = 0.0f;
    public float mainHandRotY = 0.0f;
    public float mainHandRotZ = 0.0f;
    public float offHandRotX = 0.0f;
    public float offHandRotY = 0.0f;
    public float offHandRotZ = 0.0f;
    public HudPos cpsHud = new HudPos(true, 4, 16);
    public HudPos pingHud = new HudPos(true, 4, 28);
    public HudPos coordsHud = new HudPos(false, 4, 40);
    public HudPos reachHud = new HudPos(true, 4, 52);
    public HudPos comboHud = new HudPos(true, -1, 80);
    public HudPos armorHud = new HudPos(true, -1, -1);
    public HudPos potionHud = new HudPos(true, -2, 4);
    public HudPos keystrokesHud = new HudPos(false, -2, -2);
    public boolean hitMarker = true;
    public int hitMarkerColor = -1;
    public float damageTintStrength = 1.0f;
    public boolean noHurtCamera = false;
    public boolean noSprintFov = false;
    public float crosshairScale = 1.0f;
    public int crosshairColor = -1;
    public int blockOutlineColor = 0x66000000;
    public SprintMode sprintMode = SprintMode.VANILLA;
    public SneakMode sneakMode = SneakMode.VANILLA;
    public int quickSwapSlot = 1;

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("pvpskill.json");
    }

    public static PvpSkillConfig load() {
        Path p = path();
        if (!Files.exists(p)) {
            PvpSkillConfig fresh = new PvpSkillConfig();
            fresh.save();
            return fresh;
        }
        try {
            String json = Files.readString(p);
            PvpSkillConfig cfg = GSON.fromJson(json, PvpSkillConfig.class);
            if (cfg == null) {
                cfg = new PvpSkillConfig();
            }
            cfg.fillDefaults();
            boolean migrated = cfg.migrate();
            cfg.clamp();
            if (migrated) {
                cfg.save();
            }
            return cfg;
        } catch (JsonSyntaxException | IOException e) {
            PvpSkill.LOGGER.warn("Failed to read {}, falling back to defaults: {}", p, e.getMessage());
            return new PvpSkillConfig();
        }
    }

    public void save() {
        this.clamp();
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), GSON.toJson(this));
        } catch (IOException e) {
            PvpSkill.LOGGER.warn("Failed to write {}: {}", path(), e.getMessage());
        }
    }

    /**
     * Migrates legacy config values to their current defaults.
     * Returns true when anything was changed so the caller can persist the update.
     *
     * The old mctiers.com API backend went offline; its replacement lives at
     * pvptiers.com. Users upgrading from 1.0.1 keep their stale URL in their
     * config file and need to be bumped to the new endpoint automatically.
     */
    private boolean migrate() {
        boolean changed = false;
        if (this.apiBaseUrl != null
                && (this.apiBaseUrl.startsWith("https://mctiers.com/")
                        || this.apiBaseUrl.startsWith("http://mctiers.com/"))) {
            PvpSkill.LOGGER.info("Migrating legacy apiBaseUrl {} -> {}", this.apiBaseUrl, DEFAULT_API_BASE_URL);
            this.apiBaseUrl = DEFAULT_API_BASE_URL;
            changed = true;
        }
        return changed;
    }

    private void fillDefaults() {
        if (this.cpsHud == null) {
            this.cpsHud = new HudPos(true, 4, 16);
        }
        if (this.pingHud == null) {
            this.pingHud = new HudPos(true, 4, 28);
        }
        if (this.coordsHud == null) {
            this.coordsHud = new HudPos(false, 4, 40);
        }
        if (this.reachHud == null) {
            this.reachHud = new HudPos(true, 4, 52);
        }
        if (this.comboHud == null) {
            this.comboHud = new HudPos(true, -1, 80);
        }
        if (this.armorHud == null) {
            this.armorHud = new HudPos(true, -1, -1);
        }
        if (this.potionHud == null) {
            this.potionHud = new HudPos(true, -2, 4);
        }
        if (this.keystrokesHud == null) {
            this.keystrokesHud = new HudPos(false, -2, -2);
        }
        if (this.sprintMode == null) {
            this.sprintMode = SprintMode.VANILLA;
        }
        if (this.sneakMode == null) {
            this.sneakMode = SneakMode.VANILLA;
        }
    }

    public void clamp() {
        if (this.entityRenderDistanceChunks < 0) {
            this.entityRenderDistanceChunks = 0;
        }
        if (this.entityRenderDistanceChunks > 256) {
            this.entityRenderDistanceChunks = 256;
        }
        if (this.displayGamemode == null) {
            this.displayGamemode = Gamemode.SWORD;
        }
        if (this.apiBaseUrl == null || this.apiBaseUrl.isBlank()) {
            this.apiBaseUrl = DEFAULT_API_BASE_URL;
        }
        if (this.damageTintStrength < 0.0f) {
            this.damageTintStrength = 0.0f;
        }
        if (this.damageTintStrength > 4.0f) {
            this.damageTintStrength = 4.0f;
        }
        if (this.crosshairScale < 0.25f) {
            this.crosshairScale = 0.25f;
        }
        if (this.crosshairScale > 4.0f) {
            this.crosshairScale = 4.0f;
        }
        if (this.quickSwapSlot < 1) {
            this.quickSwapSlot = 1;
        }
        if (this.quickSwapSlot > 9) {
            this.quickSwapSlot = 9;
        }
        this.clampScale();
    }

    private void clampScale() {
        this.mainHandScaleX = clamp01to4(this.mainHandScaleX);
        this.mainHandScaleY = clamp01to4(this.mainHandScaleY);
        this.mainHandScaleZ = clamp01to4(this.mainHandScaleZ);
        this.offHandScaleX = clamp01to4(this.offHandScaleX);
        this.offHandScaleY = clamp01to4(this.offHandScaleY);
        this.offHandScaleZ = clamp01to4(this.offHandScaleZ);
    }

    private static float clamp01to4(float v) {
        if (v < 0.1f) {
            return 0.1f;
        }
        if (v > 4.0f) {
            return 4.0f;
        }
        return v;
    }

    public double hardCullDistanceBlocks() {
        return 4096.0;
    }

    public boolean isEntityDistanceOverrideActive() {
        return this.entityRenderDistanceChunks > 0;
    }

    public double entityRenderDistanceSquaredBlocks() {
        double blocks = (double) this.entityRenderDistanceChunks * 16.0;
        return blocks * blocks;
    }

    @Environment(EnvType.CLIENT)
    public static final class HudPos {
        public boolean enabled;
        public int x;
        public int y;

        public HudPos() {
            this(true, 4, 4);
        }

        public HudPos(boolean enabled, int x, int y) {
            this.enabled = enabled;
            this.x = x;
            this.y = y;
        }
    }

    @Environment(EnvType.CLIENT)
    public enum SprintMode {
        VANILLA,
        ALWAYS,
        TOGGLE
    }

    @Environment(EnvType.CLIENT)
    public enum SneakMode {
        VANILLA,
        TOGGLE
    }
}

