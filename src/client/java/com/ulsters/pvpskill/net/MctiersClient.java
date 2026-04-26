package com.ulsters.pvpskill.net;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.ulsters.pvpskill.PvpSkill;
import com.ulsters.pvpskill.data.Profile;
import com.ulsters.pvpskill.data.TierRank;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Async HTTP client for the mctiers.com v2 API, with an in-memory cache.
 * <p>
 * Documented at <a href="https://mctiers.com/docs/v2">https://mctiers.com/docs/v2</a>.
 * A miss is cached as {@link Optional#empty()} so we don't re-hit the API on every lookup.
 */
public final class MctiersClient {
	private static final String USER_AGENT = "PvpSkill-Fabric-Mod/1.0 (+https://github.com/Ulsters/PvpSkill)";
	private static final Duration CACHE_TTL = Duration.ofMinutes(5);
	private static final Duration NEGATIVE_CACHE_TTL = Duration.ofMinutes(2);
	private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

	private final HttpClient http = HttpClient.newBuilder()
		.connectTimeout(Duration.ofSeconds(5))
		.followRedirects(HttpClient.Redirect.NORMAL)
		.build();
	private final Gson gson = new Gson();
	private final Map<String, CacheEntry> byName = new ConcurrentHashMap<>();
	private final Map<UUID, CacheEntry> byUuid = new ConcurrentHashMap<>();

	private String apiBaseUrl;

	public MctiersClient(String apiBaseUrl) {
		this.apiBaseUrl = apiBaseUrl;
	}

	public void setApiBaseUrl(String apiBaseUrl) {
		this.apiBaseUrl = apiBaseUrl;
		byName.clear();
		byUuid.clear();
	}

	public void clearCache() {
		byName.clear();
		byUuid.clear();
	}

	public CompletableFuture<Optional<Profile>> fetchByName(String name) {
		String key = name.toLowerCase(Locale.ROOT);
		CacheEntry cached = byName.get(key);
		if (cached != null && !cached.isExpired()) {
			return CompletableFuture.completedFuture(cached.profile);
		}
		String url = apiBaseUrl + "/profile/by-name/" + encode(name);
		return request(url).thenApply(opt -> {
			byName.put(key, new CacheEntry(opt));
			opt.ifPresent(p -> byUuid.put(p.uuid(), new CacheEntry(opt)));
			return opt;
		});
	}

	/**
	 * Fetch the overall top-N leaderboard. Each entry is a sparse {@link Profile}
	 * (only name + uuid + points are guaranteed; rankings map is empty).
	 */
	public CompletableFuture<java.util.List<Profile>> fetchOverall(int count) {
		String url = apiBaseUrl + "/mode/overall?count=" + Math.max(1, Math.min(100, count));
		HttpRequest req = HttpRequest.newBuilder(URI.create(url))
			.timeout(REQUEST_TIMEOUT)
			.header("User-Agent", USER_AGENT)
			.header("Accept", "application/json")
			.GET()
			.build();
		return http.sendAsync(req, HttpResponse.BodyHandlers.ofString())
			.thenApply(resp -> {
				if (resp.statusCode() / 100 != 2) {
					PvpSkill.LOGGER.warn("mctiers.com returned HTTP {} for {}", resp.statusCode(), url);
					return java.util.List.<Profile>of();
				}
				try {
					java.util.List<Profile> out = new java.util.ArrayList<>();
					com.google.gson.JsonArray arr = gson.fromJson(resp.body(), com.google.gson.JsonArray.class);
					int rank = 1;
					for (JsonElement el : arr) {
						if (!el.isJsonObject()) continue;
						JsonObject o = el.getAsJsonObject();
						UUID uuid = parseUuid(optString(o, "uuid"));
						String name = optString(o, "name");
						String region = optString(o, "region");
						int points = optInt(o, "points");
						long overall = o.has("overall") && !o.get("overall").isJsonNull() ? o.get("overall").getAsLong() : rank;
						out.add(new Profile(uuid, name, region, points, overall, Map.of()));
						rank++;
					}
					return out;
				} catch (Exception e) {
					PvpSkill.LOGGER.warn("failed to parse mctiers.com leaderboard from {}: {}", url, e.getMessage());
					return java.util.List.<Profile>of();
				}
			})
			.exceptionally(err -> {
				PvpSkill.LOGGER.warn("mctiers.com leaderboard request to {} failed: {}", url, err.getMessage());
				return java.util.List.of();
			});
	}

	public CompletableFuture<Optional<Profile>> fetchByUuid(UUID uuid) {
		CacheEntry cached = byUuid.get(uuid);
		if (cached != null && !cached.isExpired()) {
			return CompletableFuture.completedFuture(cached.profile);
		}
		String url = apiBaseUrl + "/profile/" + uuid.toString();
		return request(url).thenApply(opt -> {
			byUuid.put(uuid, new CacheEntry(opt));
			opt.ifPresent(p -> byName.put(p.name().toLowerCase(Locale.ROOT), new CacheEntry(opt)));
			return opt;
		});
	}

	private CompletableFuture<Optional<Profile>> request(String url) {
		HttpRequest req = HttpRequest.newBuilder(URI.create(url))
			.timeout(REQUEST_TIMEOUT)
			.header("User-Agent", USER_AGENT)
			.header("Accept", "application/json")
			.GET()
			.build();

		return http.sendAsync(req, HttpResponse.BodyHandlers.ofString())
			.thenApply(resp -> {
				int code = resp.statusCode();
				if (code == 404) return Optional.<Profile>empty();
				if (code / 100 != 2) {
					PvpSkill.LOGGER.warn("mctiers.com returned HTTP {} for {}", code, url);
					return Optional.<Profile>empty();
				}
				try {
					return Optional.of(parseProfile(resp.body()));
				} catch (Exception e) {
					PvpSkill.LOGGER.warn("Failed to parse mctiers.com response from {}", url, e);
					return Optional.<Profile>empty();
				}
			})
			.exceptionally(err -> {
				PvpSkill.LOGGER.warn("mctiers.com request to {} failed: {}", url, err.getMessage());
				return Optional.empty();
			});
	}

	private Profile parseProfile(String body) {
		JsonObject json = gson.fromJson(body, JsonObject.class);
		UUID uuid = parseUuid(json.get("uuid").getAsString());
		String name = json.get("name").getAsString();
		String region = optString(json, "region");
		int points = optInt(json, "points");
		long overall = optLong(json, "overall");

		Map<String, TierRank> rankings = new HashMap<>();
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
					optBool(r, "retired")
				);
				rankings.put(e.getKey(), tr);
			}
		}
		return new Profile(uuid, name, region, points, overall, Map.copyOf(rankings));
	}

	private static UUID parseUuid(String s) {
		String trimmed = s.replace("-", "");
		if (trimmed.length() != 32) return UUID.fromString(s);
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
		return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8);
	}

	private record CacheEntry(Optional<Profile> profile, long expiresAtMillis) {
		CacheEntry(Optional<Profile> profile) {
			this(profile, System.currentTimeMillis() + (profile.isPresent() ? CACHE_TTL : NEGATIVE_CACHE_TTL).toMillis());
		}

		boolean isExpired() {
			return System.currentTimeMillis() > expiresAtMillis;
		}
	}
}
