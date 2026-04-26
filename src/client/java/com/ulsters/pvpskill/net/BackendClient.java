package com.ulsters.pvpskill.net;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.ulsters.pvpskill.PvpSkill;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Async HTTP client for the PvpSkill backend (FastAPI service).
 * <p>
 * Used for the Discord-account verification flow:
 * <ol>
 *   <li>{@link #verifyStart(UUID, String)} → backend returns a short code for the user</li>
 *   <li>player pastes the code into the Discord verify channel</li>
 *   <li>{@link #linkByUuid(UUID)} confirms the link succeeded</li>
 * </ol>
 * <p>
 * Soft-fails: if the backend is unreachable the result is an empty Optional and
 * the caller falls back to "feature unavailable" messaging — no crashes.
 */
public final class BackendClient {
	private static final String USER_AGENT = "PvpSkill-Fabric-Mod/1.1 (+https://github.com/ItsN4x/PvpSkill)";
	private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

	private final HttpClient http = HttpClient.newBuilder()
		.connectTimeout(Duration.ofSeconds(5))
		.followRedirects(HttpClient.Redirect.NORMAL)
		.build();
	private final Gson gson = new Gson();

	private String baseUrl;

	public BackendClient(String baseUrl) {
		this.baseUrl = stripTrailingSlash(baseUrl);
	}

	public void setBaseUrl(String baseUrl) {
		this.baseUrl = stripTrailingSlash(baseUrl);
	}

	public String getBaseUrl() {
		return baseUrl;
	}

	public CompletableFuture<Optional<VerifyStart>> verifyStart(UUID uuid, String name) {
		JsonObject body = new JsonObject();
		body.addProperty("mc_uuid", uuid.toString());
		body.addProperty("mc_name", name);
		HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/verify/start"))
			.timeout(REQUEST_TIMEOUT)
			.header("User-Agent", USER_AGENT)
			.header("Accept", "application/json")
			.header("Content-Type", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
			.build();
		return send(req).thenApply(opt -> opt.map(json -> new VerifyStart(
			json.get("code").getAsString(),
			json.has("expires_in") ? json.get("expires_in").getAsInt() : 600,
			json.has("channel_id") ? json.get("channel_id").getAsString() : "",
			json.has("guild_id") ? json.get("guild_id").getAsString() : "",
			json.has("invite_url") ? json.get("invite_url").getAsString() : ""
		)));
	}

	public CompletableFuture<Optional<LinkStatus>> linkByUuid(UUID uuid) {
		HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/link/by-uuid/" + uuid))
			.timeout(REQUEST_TIMEOUT)
			.header("User-Agent", USER_AGENT)
			.header("Accept", "application/json")
			.GET()
			.build();
		return send(req).thenApply(opt -> opt.map(json -> new LinkStatus(
			json.get("linked").getAsBoolean(),
			json.has("discord_id") && !json.get("discord_id").isJsonNull() ? json.get("discord_id").getAsString() : null,
			json.has("linked_at") && !json.get("linked_at").isJsonNull() ? json.get("linked_at").getAsLong() : 0L
		)));
	}

	public CompletableFuture<Optional<LinkStatus>> unlink(UUID uuid) {
		JsonObject body = new JsonObject();
		body.addProperty("mc_uuid", uuid.toString());
		HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/link/unlink"))
			.timeout(REQUEST_TIMEOUT)
			.header("User-Agent", USER_AGENT)
			.header("Accept", "application/json")
			.header("Content-Type", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
			.build();
		return send(req).thenApply(opt -> opt.map(json -> new LinkStatus(
			json.get("linked").getAsBoolean(), null, 0L
		)));
	}

	private CompletableFuture<Optional<JsonObject>> send(HttpRequest req) {
		return http.sendAsync(req, HttpResponse.BodyHandlers.ofString())
			.thenApply(resp -> {
				int code = resp.statusCode();
				if (code / 100 != 2) {
					PvpSkill.LOGGER.warn("backend returned HTTP {} for {}", code, req.uri());
					return Optional.<JsonObject>empty();
				}
				try {
					return Optional.of(gson.fromJson(resp.body(), JsonObject.class));
				} catch (Exception e) {
					PvpSkill.LOGGER.warn("failed to parse backend response from {}: {}", req.uri(), e.getMessage());
					return Optional.<JsonObject>empty();
				}
			})
			.exceptionally(err -> {
				PvpSkill.LOGGER.warn("backend request to {} failed: {}", req.uri(), err.getMessage());
				return Optional.empty();
			});
	}

	private static String stripTrailingSlash(String s) {
		return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
	}

	public record VerifyStart(String code, int expiresIn, String channelId, String guildId, String inviteUrl) {}
	public record LinkStatus(boolean linked, String discordId, long linkedAt) {}
}
