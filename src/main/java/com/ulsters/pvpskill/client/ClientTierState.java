package com.ulsters.pvpskill.client;

import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.data.Profile;
import com.ulsters.pvpskill.net.MctiersClient;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class ClientTierState {
    private final MctiersClient api;
    private final PvpSkillConfig config;
    private final ConcurrentHashMap<UUID, Optional<Profile>> byUuid = new ConcurrentHashMap();
    private final ConcurrentHashMap<String, Optional<Profile>> byName = new ConcurrentHashMap();
    private final ConcurrentHashMap<UUID, Boolean> inflightUuid = new ConcurrentHashMap();
    private final ConcurrentHashMap<String, Boolean> inflightName = new ConcurrentHashMap();
    private volatile UUID ownUuid;

    public ClientTierState(MctiersClient api, PvpSkillConfig config) {
        this.api = api;
        this.config = config;
    }

    public void clearCache() {
        this.byUuid.clear();
        this.byName.clear();
        this.inflightUuid.clear();
        this.inflightName.clear();
    }

    public Optional<Profile> ownProfile() {
        return this.ownUuid == null ? Optional.empty() : this.byUuid.getOrDefault(this.ownUuid, Optional.empty());
    }

    public Optional<Profile> peekByUuid(UUID uuid) {
        if (uuid == null) {
            return Optional.empty();
        }
        return this.byUuid.getOrDefault(uuid, Optional.empty());
    }

    public Optional<Profile> peekByName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        return this.byName.getOrDefault(name.toLowerCase(Locale.ROOT), Optional.empty());
    }

    public void requestByUuid(UUID uuid) {
        if (uuid == null) {
            return;
        }
        if (this.ownUuid == null) {
            this.ownUuid = uuid;
        }
        if (this.byUuid.containsKey(uuid) || this.inflightUuid.putIfAbsent(uuid, Boolean.TRUE) != null) {
            return;
        }
        this.api.fetchByUuid(uuid).whenComplete((opt, err) -> {
            this.inflightUuid.remove(uuid);
            if (opt == null) {
                return;
            }
            this.byUuid.put(uuid, (Optional<Profile>)opt);
            opt.ifPresent(p -> this.byName.put(p.name().toLowerCase(Locale.ROOT), (Optional<Profile>)opt));
        });
    }

    public void requestByName(String name) {
        if (name == null || name.isBlank()) {
            return;
        }
        String key = name.toLowerCase(Locale.ROOT);
        if (this.byName.containsKey(key) || this.inflightName.putIfAbsent(key, Boolean.TRUE) != null) {
            return;
        }
        this.api.fetchByName(name).whenComplete((opt, err) -> {
            this.inflightName.remove(key);
            if (opt == null) {
                return;
            }
            this.byName.put(key, (Optional<Profile>)opt);
            opt.ifPresent(p -> this.byUuid.put(p.uuid(), (Optional<Profile>)opt));
        });
    }

    public PvpSkillConfig config() {
        return this.config;
    }
}

