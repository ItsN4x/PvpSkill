package com.ulsters.pvpskill.client.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.ulsters.pvpskill.client.ClientTierState;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.data.Gamemode;
import com.ulsters.pvpskill.data.Profile;
import com.ulsters.pvpskill.data.TierRank;
import com.ulsters.pvpskill.net.MctiersClient;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public final class PvpSkillCommand {
	private PvpSkillCommand() {}

	public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher,
	                            MctiersClient api,
	                            ClientTierState state,
	                            PvpSkillConfig config) {
		dispatcher.register(literal("pvpskill")
			.executes(ctx -> showHelp(ctx.getSource()))
			.then(literal("help").executes(ctx -> showHelp(ctx.getSource())))
			.then(literal("reload").executes(ctx -> {
				api.clearCache();
				state.clearCache();
				ctx.getSource().sendFeedback(Text.literal("[PvpSkill] cache cleared").formatted(Formatting.GREEN));
				return 1;
			}))
			.then(literal("config").executes(ctx -> {
				MinecraftClient.getInstance().send(() ->
					MinecraftClient.getInstance().setScreen(
						new com.ulsters.pvpskill.client.screen.PvpSkillConfigScreen(null)));
				return 1;
			}))
			.then(literal("gamemode")
				.then(argument("gamemode", StringArgumentType.word())
					.suggests(gamemodeSuggestions())
					.executes(ctx -> {
						String slug = StringArgumentType.getString(ctx, "gamemode");
						Optional<Gamemode> g = Gamemode.fromSlug(slug);
						if (g.isEmpty()) {
							ctx.getSource().sendError(Text.literal("Unknown gamemode: " + slug));
							return 0;
						}
						config.displayGamemode = g.get();
						config.save();
						ctx.getSource().sendFeedback(Text.literal("[PvpSkill] display gamemode set to " + g.get().displayName()).formatted(Formatting.GREEN));
						return 1;
					})))
			.then(argument("player", StringArgumentType.word())
				.suggests(playerSuggestions())
				.executes(ctx -> lookupByName(ctx, api, StringArgumentType.getString(ctx, "player")))));

		// Alias: /tier <player>
		dispatcher.register(literal("tier")
			.executes(ctx -> showHelp(ctx.getSource()))
			.then(argument("player", StringArgumentType.word())
				.suggests(playerSuggestions())
				.executes(ctx -> lookupByName(ctx, api, StringArgumentType.getString(ctx, "player")))));
	}

	private static int lookupByName(CommandContext<FabricClientCommandSource> ctx, MctiersClient api, String name) {
		FabricClientCommandSource src = ctx.getSource();
		src.sendFeedback(Text.literal("[PvpSkill] looking up " + name + "...").formatted(Formatting.GRAY));
		api.fetchByName(name).thenAccept(opt -> MinecraftClient.getInstance().execute(() -> {
			if (opt.isEmpty()) {
				src.sendError(Text.literal("[PvpSkill] no tier data for " + name));
				return;
			}
			sendProfile(src, opt.get());
		}));
		return 1;
	}

	private static void sendProfile(FabricClientCommandSource src, Profile profile) {
		src.sendFeedback(Text.literal("── ")
			.append(Text.literal(profile.name()).formatted(Formatting.WHITE, Formatting.BOLD))
			.append(Text.literal(" · ").formatted(Formatting.DARK_GRAY))
			.append(Text.literal(profile.region().isEmpty() ? "??" : profile.region()).formatted(Formatting.GRAY))
			.append(Text.literal(" · ").formatted(Formatting.DARK_GRAY))
			.append(Text.literal(profile.points() + " pts").formatted(Formatting.YELLOW))
			.append(Text.literal(" · ").formatted(Formatting.DARK_GRAY))
			.append(Text.literal("#" + profile.overall()).formatted(Formatting.AQUA))
			.append(Text.literal(" ──").formatted(Formatting.DARK_GRAY)));

		if (profile.rankings().isEmpty()) {
			src.sendFeedback(Text.literal("  (no ranked gamemodes)").formatted(Formatting.DARK_GRAY));
			return;
		}

		for (Map.Entry<String, TierRank> e : profile.rankings().entrySet()) {
			Gamemode g = Gamemode.fromSlug(e.getKey()).orElse(null);
			String label = g != null ? g.displayName() : e.getKey();
			src.sendFeedback(Text.literal("  " + pad(label, 10) + " ").formatted(Formatting.GRAY)
				.append(e.getValue().asText()));
		}
	}

	private static String pad(String s, int n) {
		if (s.length() >= n) return s;
		StringBuilder sb = new StringBuilder(s);
		while (sb.length() < n) sb.append(' ');
		return sb.toString();
	}

	private static int showHelp(FabricClientCommandSource src) {
		src.sendFeedback(Text.literal("PvpSkill commands:").formatted(Formatting.GOLD, Formatting.BOLD));
		src.sendFeedback(Text.literal("  /pvpskill <player>        ").formatted(Formatting.GRAY)
			.append(Text.literal("- look up tier-list rankings").formatted(Formatting.WHITE)));
		src.sendFeedback(Text.literal("  /tier <player>            ").formatted(Formatting.GRAY)
			.append(Text.literal("- alias of the above").formatted(Formatting.WHITE)));
		src.sendFeedback(Text.literal("  /pvpskill gamemode <id>   ").formatted(Formatting.GRAY)
			.append(Text.literal("- set gamemode shown in tab list").formatted(Formatting.WHITE)));
		src.sendFeedback(Text.literal("  /pvpskill reload          ").formatted(Formatting.GRAY)
			.append(Text.literal("- clear cached tier data").formatted(Formatting.WHITE)));
		src.sendFeedback(Text.literal("  /pvpskill help            ").formatted(Formatting.GRAY)
			.append(Text.literal("- show this help").formatted(Formatting.WHITE)));
		return 1;
	}

	private static SuggestionProvider<FabricClientCommandSource> gamemodeSuggestions() {
		return (ctx, builder) -> {
			String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
			for (Gamemode g : Gamemode.values()) {
				if (g.slug().startsWith(remaining)) builder.suggest(g.slug());
			}
			return builder.buildFuture();
		};
	}

	private static SuggestionProvider<FabricClientCommandSource> playerSuggestions() {
		return (ctx, builder) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.getNetworkHandler() != null) {
				String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
				mc.getNetworkHandler().getPlayerList().forEach(e -> {
					String n = e.getProfile().getName();
					if (n.toLowerCase(Locale.ROOT).startsWith(remaining)) builder.suggest(n);
				});
			}
			return builder.buildFuture();
		};
	}
}
