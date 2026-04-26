package com.ulsters.pvpskill.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.ulsters.pvpskill.PvpSkill;
import com.ulsters.pvpskill.data.Gamemode;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persistent, user-editable configuration for PvpSkill.
 * Loaded from {@code config/pvpskill.json} on startup; saved whenever fields change via the config screen.
 */
public final class PvpSkillConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public static final int ENTITY_DISTANCE_MIN_CHUNKS = 8;
	public static final int ENTITY_DISTANCE_SOFT_WARN_CHUNKS = 128;
	public static final int ENTITY_DISTANCE_HARD_CAP_CHUNKS = 256;

	// ───────── Tier list ─────────
	public String apiBaseUrl = "https://mctiers.com/api/v2";
	/** PvpSkill backend base URL — used for Discord verify/link, leaderboards, etc. */
	public String backendBaseUrl = "https://pvpskill-backend.fly.dev";
	public Gamemode displayGamemode = Gamemode.SWORD;
	public boolean showTabListBadges = true;
	public boolean showOwnHudBadge = true;
	public int hudX = 4;
	public int hudY = 4;

	// ───────── Entity render distance ─────────
	/** Extended entity render distance in chunks. 0 = vanilla behaviour. */
	public int entityRenderDistanceChunks = 0;

	// ───────── Held item transforms ─────────
	/** Held item first-person position offsets, in pixels (1/16 block). */
	public float mainHandOffsetX = 0.0f;
	public float mainHandOffsetY = 0.0f;
	public float mainHandOffsetZ = 0.0f;
	public float offHandOffsetX = 0.0f;
	public float offHandOffsetY = 0.0f;
	public float offHandOffsetZ = 0.0f;

	/** Held item first-person scale per axis. 1.0 = vanilla. */
	public float mainHandScaleX = 1.0f;
	public float mainHandScaleY = 1.0f;
	public float mainHandScaleZ = 1.0f;
	public float offHandScaleX = 1.0f;
	public float offHandScaleY = 1.0f;
	public float offHandScaleZ = 1.0f;

	/** Held item first-person rotation in degrees. 0 = vanilla. */
	public float mainHandRotX = 0.0f;
	public float mainHandRotY = 0.0f;
	public float mainHandRotZ = 0.0f;
	public float offHandRotX = 0.0f;
	public float offHandRotY = 0.0f;
	public float offHandRotZ = 0.0f;

	// ───────── HUD modules ─────────
	public HudPos cpsHud = new HudPos(true, 4, 16);
	public HudPos pingHud = new HudPos(true, 4, 28);
	public HudPos coordsHud = new HudPos(false, 4, 40);
	public HudPos reachHud = new HudPos(true, 4, 52);
	public HudPos comboHud = new HudPos(true, -1, 80); // -1 means centered
	public HudPos armorHud = new HudPos(true, -1, -1); // both -1 = above hotbar
	public HudPos potionHud = new HudPos(true, -2, 4); // -2 = right edge
	public HudPos keystrokesHud = new HudPos(false, -2, -2); // bottom-right

	// ───────── Visual tweaks ─────────
	public boolean hitMarker = true;
	public int hitMarkerColor = 0xFFFFFFFF;
	/** 0.0 = no damage tint, 1.0 = vanilla, 2.0 = double. */
	public float damageTintStrength = 1.0f;
	public boolean noHurtCamera = false;
	public boolean noSprintFov = false;
	public float crosshairScale = 1.0f;
	public int crosshairColor = 0xFFFFFFFF; // ARGB; 0 = vanilla
	public int blockOutlineColor = 0x66000000; // ARGB; default vanilla black

	// ───────── Input ─────────
	public SprintMode sprintMode = SprintMode.VANILLA;
	public SneakMode sneakMode = SneakMode.VANILLA;
	/** Pixels of mouse movement before quick-swap fires (deadzone). */
	public int quickSwapSlot = 1; // 1-9, hotbar slot to swap with main hand on keybind

	public enum SprintMode { VANILLA, ALWAYS, TOGGLE }
	public enum SneakMode { VANILLA, TOGGLE }

	public static final class HudPos {
		public boolean enabled;
		public int x;
		public int y;

		public HudPos() { this(true, 4, 4); }
		public HudPos(boolean enabled, int x, int y) {
			this.enabled = enabled;
			this.x = x;
			this.y = y;
		}
	}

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
			if (cfg == null) cfg = new PvpSkillConfig();
			cfg.fillDefaults();
			cfg.clamp();
			return cfg;
		} catch (IOException | com.google.gson.JsonSyntaxException e) {
			PvpSkill.LOGGER.warn("Failed to read {}, falling back to defaults: {}", p, e.getMessage());
			return new PvpSkillConfig();
		}
	}

	public void save() {
		clamp();
		try {
			Files.createDirectories(path().getParent());
			Files.writeString(path(), GSON.toJson(this));
		} catch (IOException e) {
			PvpSkill.LOGGER.warn("Failed to write {}: {}", path(), e.getMessage());
		}
	}

	private void fillDefaults() {
		// Replace nulls from older config files so we don't NPE.
		if (cpsHud == null) cpsHud = new HudPos(true, 4, 16);
		if (pingHud == null) pingHud = new HudPos(true, 4, 28);
		if (coordsHud == null) coordsHud = new HudPos(false, 4, 40);
		if (reachHud == null) reachHud = new HudPos(true, 4, 52);
		if (comboHud == null) comboHud = new HudPos(true, -1, 80);
		if (armorHud == null) armorHud = new HudPos(true, -1, -1);
		if (potionHud == null) potionHud = new HudPos(true, -2, 4);
		if (keystrokesHud == null) keystrokesHud = new HudPos(false, -2, -2);
		if (sprintMode == null) sprintMode = SprintMode.VANILLA;
		if (sneakMode == null) sneakMode = SneakMode.VANILLA;
	}

	public void clamp() {
		if (entityRenderDistanceChunks < 0) entityRenderDistanceChunks = 0;
		if (entityRenderDistanceChunks > ENTITY_DISTANCE_HARD_CAP_CHUNKS) {
			entityRenderDistanceChunks = ENTITY_DISTANCE_HARD_CAP_CHUNKS;
		}
		if (displayGamemode == null) displayGamemode = Gamemode.SWORD;
		if (apiBaseUrl == null || apiBaseUrl.isBlank()) apiBaseUrl = "https://mctiers.com/api/v2";
		if (damageTintStrength < 0) damageTintStrength = 0;
		if (damageTintStrength > 4) damageTintStrength = 4;
		if (crosshairScale < 0.25f) crosshairScale = 0.25f;
		if (crosshairScale > 4f) crosshairScale = 4f;
		if (quickSwapSlot < 1) quickSwapSlot = 1;
		if (quickSwapSlot > 9) quickSwapSlot = 9;
		clampScale();
	}

	private void clampScale() {
		mainHandScaleX = clamp01to4(mainHandScaleX);
		mainHandScaleY = clamp01to4(mainHandScaleY);
		mainHandScaleZ = clamp01to4(mainHandScaleZ);
		offHandScaleX = clamp01to4(offHandScaleX);
		offHandScaleY = clamp01to4(offHandScaleY);
		offHandScaleZ = clamp01to4(offHandScaleZ);
	}

	private static float clamp01to4(float v) {
		if (v < 0.1f) return 0.1f;
		if (v > 4.0f) return 4.0f;
		return v;
	}

	/** Hard cull distance in blocks; entities farther than this are never rendered. */
	public double hardCullDistanceBlocks() {
		return ENTITY_DISTANCE_HARD_CAP_CHUNKS * 16.0;
	}

	/** Whether the extended entity render distance feature is active (non-zero chunk override). */
	public boolean isEntityDistanceOverrideActive() {
		return entityRenderDistanceChunks > 0;
	}

	/** Distance squared (in blocks) used to decide if an entity should render. */
	public double entityRenderDistanceSquaredBlocks() {
		return (double) entityRenderDistanceChunks * 16.0 * (double) entityRenderDistanceChunks * 16.0;
	}
}
