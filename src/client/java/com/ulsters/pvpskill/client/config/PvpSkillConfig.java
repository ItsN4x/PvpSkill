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

	public String apiBaseUrl = "https://mctiers.com/api/v2";
	public Gamemode displayGamemode = Gamemode.SWORD;

	public boolean showTabListBadges = true;
	public boolean showOwnHudBadge = true;
	public int hudX = 4;
	public int hudY = 4;

	/** Extended entity render distance in chunks. 0 = vanilla behaviour. */
	public int entityRenderDistanceChunks = 0;

	/** Held item first-person position offsets, in pixels (1/16 block). */
	public float mainHandOffsetX = 0.0f;
	public float mainHandOffsetY = 0.0f;
	public float mainHandOffsetZ = 0.0f;
	public float offHandOffsetX = 0.0f;
	public float offHandOffsetY = 0.0f;
	public float offHandOffsetZ = 0.0f;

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

	public void clamp() {
		if (entityRenderDistanceChunks < 0) entityRenderDistanceChunks = 0;
		if (entityRenderDistanceChunks > ENTITY_DISTANCE_HARD_CAP_CHUNKS) {
			entityRenderDistanceChunks = ENTITY_DISTANCE_HARD_CAP_CHUNKS;
		}
		if (displayGamemode == null) displayGamemode = Gamemode.SWORD;
		if (apiBaseUrl == null || apiBaseUrl.isBlank()) apiBaseUrl = "https://mctiers.com/api/v2";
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
