package com.ulsters.pvpskill.client;

import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.data.Profile;
import com.ulsters.pvpskill.net.MctiersClient;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Holds the tier profiles the client has fetched.
 * <p>
 * All lookups are non-blocking: the first call for a given player kicks off an async fetch
 * and immediately returns {@link Optional#empty()}; subsequent calls return the cached profile.
 * This is intentional — we never want tier rendering to stall the render thread on HTTP I/O.
 */
public final class ClientTierState {
	private final MctiersClient api;
	private final PvpSkillConfig config;
	private final ConcurrentHashMap<UUID, Optional<Profile>> byUuid = new ConcurrentHashMap<>();
	private final ConcurrentHashMap<String, Optional<Profile>> byName = new ConcurrentHashMap<>();
	private final ConcurrentHashMap<UUID, Boolean> inflightUuid = new ConcurrentHashMap<>();
	private final ConcurrentHashMap<String, Boolean> inflightName = new ConcurrentHashMap<>();
	private volatile UUID ownUuid;

	public ClientTierState(MctiersClient api, PvpSkillConfig config) {
		this.api = api;
		this.config = config;
	}

	public void clearCache() {
		byUuid.clear();
		byName.clear();
		inflightUuid.clear();
		inflightName.clear();
	}

	public Optional<Profile> ownProfile() {
		return ownUuid == null ? Optional.empty() : byUuid.getOrDefault(ownUuid, Optional.empty());
	}

	public Optional<Profile> peekByUuid(UUID uuid) {
		if (uuid == null) return Optional.empty();
		return byUuid.getOrDefault(uuid, Optional.empty());
	}

	public Optional<Profile> peekByName(String name) {
		if (name == null) return Optional.empty();
		return byName.getOrDefault(name.toLowerCase(Locale.ROOT), Optional.empty());
	}

	public void requestByUuid(UUID uuid) {
		if (uuid == null) return;
		if (ownUuid == null) ownUuid = uuid;
		if (byUuid.containsKey(uuid) || inflightUuid.putIfAbsent(uuid, Boolean.TRUE) != null) return;
		api.fetchByUuid(uuid).whenComplete((opt, err) -> {
			inflightUuid.remove(uuid);
			if (opt == null) return;
			byUuid.put(uuid, opt);
			opt.ifPresent(p -> byName.put(p.name().toLowerCase(Locale.ROOT), opt));
		});
	}

	public void requestByName(String name) {
		if (name == null || name.isBlank()) return;
		String key = name.toLowerCase(Locale.ROOT);
		if (byName.containsKey(key) || inflightName.putIfAbsent(key, Boolean.TRUE) != null) return;
		api.fetchByName(name).whenComplete((opt, err) -> {
			inflightName.remove(key);
			if (opt == null) return;
			byName.put(key, opt);
			opt.ifPresent(p -> byUuid.put(p.uuid(), opt));
		});
	}

	public PvpSkillConfig config() {
		return config;
	}
}
