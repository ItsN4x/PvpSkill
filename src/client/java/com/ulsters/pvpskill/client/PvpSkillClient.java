package com.ulsters.pvpskill.client;

import com.ulsters.pvpskill.client.command.PvpSkillCommand;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.client.handler.CombatHandler;
import com.ulsters.pvpskill.client.handler.InputModeHandler;
import com.ulsters.pvpskill.client.hud.HudOverlays;
import com.ulsters.pvpskill.client.hud.TierHudOverlay;
import com.ulsters.pvpskill.client.input.PvpSkillKeys;
import com.ulsters.pvpskill.client.state.CombatState;
import com.ulsters.pvpskill.net.BackendClient;
import com.ulsters.pvpskill.net.MctiersClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;

public final class PvpSkillClient implements ClientModInitializer {
	private static PvpSkillConfig config;
	private static MctiersClient api;
	private static BackendClient backend;
	private static ClientTierState state;
	private static CombatState combat;

	@Override
	public void onInitializeClient() {
		config = PvpSkillConfig.load();
		api = new MctiersClient(config.apiBaseUrl);
		backend = new BackendClient(config.backendBaseUrl);
		state = new ClientTierState(api, config);
		combat = new CombatState();

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
			PvpSkillCommand.register(dispatcher, api, backend, state, config));

		HudRenderCallback.EVENT.register(new TierHudOverlay(state, config));
		HudRenderCallback.EVENT.register(new HudOverlays(combat));

		PvpSkillKeys.register();
		CombatHandler.register();
		InputModeHandler.register();

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> refreshOwnProfile(client));
		ClientLifecycleEvents.CLIENT_STARTED.register(PvpSkillClient::refreshOwnProfile);
	}

	private static void refreshOwnProfile(MinecraftClient client) {
		if (client == null || client.getSession() == null) return;
		var session = client.getSession();
		state.requestByUuid(session.getUuidOrNull());
	}

	public static PvpSkillConfig config() {
		return config;
	}

	public static MctiersClient api() {
		return api;
	}

	public static ClientTierState state() {
		return state;
	}

	public static CombatState combat() {
		return combat;
	}

	public static void onConfigChanged() {
		config.save();
		api.setApiBaseUrl(config.apiBaseUrl);
		state.clearCache();
	}
}
