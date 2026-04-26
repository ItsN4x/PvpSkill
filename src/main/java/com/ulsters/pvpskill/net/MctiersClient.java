package com.ulsters.pvpskill.net;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.ulsters.pvpskill.PvpSkill;
import com.ulsters.pvpskill.data.Profile;
import com.ulsters.pvpskill.data.TierRank;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class MctiersClient {
    private static final String USER_AGENT = "PvpSkill-Fabric-Mod/1.0 (+https://github.com/ItsN4x/PvpSkill)";
    private static final String MOJANG_NAME_TO_UUID = "https://api.mojang.com/users/profiles/minecraft/";
    private static final Duration CACHE_TTL = Duration.ofMinutes(5L);
    private static final Duration NEGATIVE_CACHE_TTL = Duration.ofMinutes(2L);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10L);

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5L))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final Gson gson = new Gson();
    private final Map<String, CacheEntry> byName = new ConcurrentHashMap<>();
    private final Map<UUID, CacheEntry> byUuid = new ConcurrentHashMap<>();
    private final Map<String, NameCacheEntry> nameToUuid = new ConcurrentHashMap<>();
    private String apiBaseUrl;

    public MctiersClient(String apiBaseUrl) {
        this.apiBaseUrl = apiBaseUrl;
    }

    public void setApiBaseUrl(String apiBaseUrl) {
        this.apiBaseUrl = apiBaseUrl;
        this.byName.clear();
        this.byUuid.clear();
        this.nameToUuid.clear();
    }

    public void clearCache() {
        this.byName.clear();
        this.byUuid.clear();
        this.nameToUuid.clear();
    }

    /**
     * Looks up a tier profile by minecraft username. pvptiers.com has no by-name endpoint,
     * so this first resolves the name to a UUID via the Mojang API and then fetches the
     * profile by UUID.
     */
    public CompletableFuture<Optional<Profile>> fetchByName(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        CacheEntry cached = this.byName.get(key);
        if (cached != null && !cached.isExpired()) {
            return CompletableFuture.completedFuture(cached.profile);
        }
        return this.resolveUuid(name).thenCompose(uuidOpt -> {
            if (uuidOpt.isEmpty()) {
                this.byName.put(key, new CacheEntry(Optional.empty()));
                return CompletableFuture.completedFuture(Optional.empty());
            }
            return this.fetchByUuid(uuidOpt.get()).thenApply(profileOpt -> {
                this.byName.put(key, new CacheEntry(profileOpt));
                return profileOpt;
            });
        });
    }

    public CompletableFuture<Optional<Profile>> fetchByUuid(UUID uuid) {
        CacheEntry cached = this.byUuid.get(uuid);
        if (cached != null && !cached.isExpired()) {
            return CompletableFuture.completedFuture(cached.profile);
        }
        String url = this.apiBaseUrl + "/profile/" + uuid.toString().replace("-", "");
        return this.requestProfile(url).thenApply(opt -> {
            this.byUuid.put(uuid, new CacheEntry(opt));
            opt.ifPresent(p -> {
                this.byName.put(p.name().toLowerCase(Locale.ROOT), new CacheEntry(opt));
                this.nameToUuid.put(p.name().toLowerCase(Locale.ROOT), new NameCacheEntry(Optional.of(p.uuid())));
            });
            return opt;
        });
    }

    private CompletableFuture<Optional<UUID>> resolveUuid(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        NameCacheEntry cached = this.nameToUuid.get(key);
        if (cached != null && !cached.isExpired()) {
            return CompletableFuture.completedFuture(cached.uuid);
        }
        String url = MOJANG_NAME_TO_UUID + encode(name);
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .GET()
                .build();
        return this.http.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .<Optional<UUID>>thenApply(resp -> {
                    int code = resp.statusCode();
                    if (code == 404 || code == 204) {
                        NameCacheEntry entry = new NameCacheEntry(Optional.empty());
                        this.nameToUuid.put(key, entry);
                        return Optional.empty();
                    }
                    if (code / 100 != 2) {
                        PvpSkill.LOGGER.warn("Mojang API returned HTTP {} for {}", code, url);
                        return Optional.empty();
                    }
                    try {
                        JsonObject json = this.gson.fromJson(resp.body(), JsonObject.class);
                        if (json == null || !json.has("id")) {
                            return Optional.empty();
                        }
                        UUID uuid = parseUuid(json.get("id").getAsString());
                        NameCacheEntry entry = new NameCacheEntry(Optional.of(uuid));
                        this.nameToUuid.put(key, entry);
                        return Optional.of(uuid);
                    } catch (Exception e) {
                        PvpSkill.LOGGER.warn("Failed to parse Mojang response from {}", url, e);
                        return Optional.empty();
                    }
                })
                .exceptionally(err -> {
                    PvpSkill.LOGGER.warn("Mojang name lookup for {} failed: {}", name, err.getMessage());
                    return Optional.empty();
                });
    }

    private CompletableFuture<Optional<Profile>> requestProfile(String url) {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .GET()
                .build();
        return this.http.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .<Optional<Profile>>thenApply(resp -> {
                    int code = resp.statusCode();
                    if (code == 404) {
                        return Optional.empty();
                    }
                    if (code / 100 != 2) {
                        PvpSkill.LOGGER.warn("Tier API returned HTTP {} for {}", code, url);
                        return Optional.empty();
                    }
                    try {
                        return Optional.of(this.parseProfile(resp.body()));
                    } catch (Exception e) {
                        PvpSkill.LOGGER.warn("Failed to parse tier API response from {}", url, e);
                        return Optional.empty();
                    }
                })
                .exceptionally(err -> {
                    PvpSkill.LOGGER.warn("Tier API request to {} failed: {}", url, err.getMessage());
                    return Optional.empty();
                });
    }

    private Profile parseProfile(String body) {
        JsonObject json = this.gson.fromJson(body, JsonObject.class);
        UUID uuid = parseUuid(json.get("uuid").getAsString());
        String name = json.get("name").getAsString();
        String region = optString(json, "region");
        int points = optInt(json, "points");
        long overall = optLong(json, "overall");
        HashMap<String, TierRank> rankings = new HashMap<>();
        JsonElement rankingsEl = json.get("rankings");
        if (rankingsEl != null && rankingsEl.isJsonObject()) {
            JsonObject rObj = rankingsEl.getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : rObj.entrySet()) {
                if (!e.getValue().isJsonObject()) continue;
                JsonObject r = e.getValue().getAsJsonObject();
                TierRank tr = new TierRank(
                        optInt(r, "tier"),
                        optInt(r, "pos"),
                        optIntNullable(r, "peak_tier"),
                        optIntNullable(r, "peak_pos"),
                        optLong(r, "attained"),
                        optBool(r, "retired"));
                rankings.put(e.getKey(), tr);
            }
        }
        return new Profile(uuid, name, region, points, overall, Map.copyOf(rankings));
    }

    private static UUID parseUuid(String s) {
        String trimmed = s.replace("-", "");
        if (trimmed.length() != 32) {
            return UUID.fromString(s);
        }
        String dashed = trimmed.substring(0, 8) + "-"
                + trimmed.substring(8, 12) + "-"
                + trimmed.substring(12, 16) + "-"
                + trimmed.substring(16, 20) + "-"
                + trimmed.substring(20, 32);
        return UUID.fromString(dashed);
    }

    private static String optString(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? "" : e.getAsString();
    }

    private static int optInt(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? 0 : e.getAsInt();
    }

    private static int optIntNullable(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? -1 : e.getAsInt();
    }

    private static long optLong(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? 0L : e.getAsLong();
    }

    private static boolean optBool(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e != null && !e.isJsonNull() && e.getAsBoolean();
    }

    private static String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    @Environment(EnvType.CLIENT)
    private record CacheEntry(Optional<Profile> profile, long expiresAtMillis) {
        CacheEntry(Optional<Profile> profile) {
            this(profile, System.currentTimeMillis()
                    + (profile.isPresent() ? CACHE_TTL : NEGATIVE_CACHE_TTL).toMillis());
        }

        boolean isExpired() {
            return System.currentTimeMillis() > this.expiresAtMillis;
        }
    }

    @Environment(EnvType.CLIENT)
    private record NameCacheEntry(Optional<UUID> uuid, long expiresAtMillis) {
        NameCacheEntry(Optional<UUID> uuid) {
            this(uuid, System.currentTimeMillis()
                    + (uuid.isPresent() ? CACHE_TTL : NEGATIVE_CACHE_TTL).toMillis());
        }

        boolean isExpired() {
            return System.currentTimeMillis() > this.expiresAtMillis;
        }
    }
}
