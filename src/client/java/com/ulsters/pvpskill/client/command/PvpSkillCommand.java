package com.ulsters.pvpskill.client.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.ulsters.pvpskill.client.ClientTierState;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.data.Gamemode;
import com.ulsters.pvpskill.data.Profile;
import com.ulsters.pvpskill.data.TierRank;
import com.ulsters.pvpskill.net.BackendClient;
import com.ulsters.pvpskill.net.MctiersClient;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public final class PvpSkillCommand {
	private PvpSkillCommand() {}

	public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher,
	                            MctiersClient api,
	                            BackendClient backend,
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
			.then(literal("discord").executes(ctx -> {
				FabricClientCommandSource src = ctx.getSource();
				MutableText link = Text.literal("https://discord.gg/8uNSjtpj5m").formatted(Formatting.AQUA, Formatting.UNDERLINE)
					.setStyle(Style.EMPTY.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, "https://discord.gg/8uNSjtpj5m"))
						.withColor(Formatting.AQUA).withUnderline(true));
				src.sendFeedback(Text.literal("[PvpSkill] join the Discord: ").formatted(Formatting.GOLD).append(link));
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
			.then(literal("verify").executes(ctx -> verifyStart(ctx, backend)))
			.then(literal("linked").executes(ctx -> linkedStatus(ctx, backend)))
			.then(literal("unlink").executes(ctx -> unlink(ctx, backend)))
			.then(literal("rank")
				.then(argument("player", StringArgumentType.word())
					.suggests(playerSuggestions())
					.executes(ctx -> rankCmd(ctx, api, StringArgumentType.getString(ctx, "player")))))
			.then(literal("profile")
				.then(argument("player", StringArgumentType.word())
					.suggests(playerSuggestions())
					.executes(ctx -> lookupByName(ctx, api, StringArgumentType.getString(ctx, "player")))))
			.then(literal("title")
				.then(argument("player", StringArgumentType.word())
					.suggests(playerSuggestions())
					.executes(ctx -> titleCmd(ctx, api, StringArgumentType.getString(ctx, "player")))))
			.then(literal("compare")
				.then(argument("player1", StringArgumentType.word())
					.suggests(playerSuggestions())
					.then(argument("player2", StringArgumentType.word())
						.suggests(playerSuggestions())
						.executes(ctx -> compareCmd(ctx, api,
							StringArgumentType.getString(ctx, "player1"),
							StringArgumentType.getString(ctx, "player2"))))))
			.then(literal("top")
				.then(argument("gamemode", StringArgumentType.word())
					.suggests(topGamemodeSuggestions())
					.executes(ctx -> topCmd(ctx, api, StringArgumentType.getString(ctx, "gamemode"), 10))
					.then(argument("count", IntegerArgumentType.integer(1, 25))
						.executes(ctx -> topCmd(ctx, api,
							StringArgumentType.getString(ctx, "gamemode"),
							IntegerArgumentType.getInteger(ctx, "count"))))))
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

	// ── lookup ────────────────────────────────────────────────────────────

	private static int lookupByName(CommandContext<FabricClientCommandSource> ctx, MctiersClient api, String name) {
		FabricClientCommandSource src = ctx.getSource();
		src.sendFeedback(Text.literal("[PvpSkill] looking up " + name + "...").formatted(Formatting.GRAY));
		api.fetchByName(name).thenAccept(opt -> MinecraftClient.getInstance().execute(() -> {
			if (opt.isEmpty()) {
				notFound(src, name);
				return;
			}
			sendProfile(src, opt.get());
		}));
		return 1;
	}

	private static void sendProfile(FabricClientCommandSource src, Profile profile) {
		String title = titleForPoints(profile.points());
		src.sendFeedback(Text.literal("── ")
			.append(Text.literal(profile.name()).formatted(Formatting.WHITE, Formatting.BOLD))
			.append(Text.literal(" · ").formatted(Formatting.DARK_GRAY))
			.append(Text.literal(profile.region().isEmpty() ? "??" : profile.region()).formatted(Formatting.GRAY))
			.append(Text.literal(" · ").formatted(Formatting.DARK_GRAY))
			.append(Text.literal(profile.points() + " pts").formatted(Formatting.YELLOW))
			.append(Text.literal(" · ").formatted(Formatting.DARK_GRAY))
			.append(Text.literal(profile.overall() > 0L ? "#" + profile.overall() : "unranked").formatted(Formatting.AQUA))
			.append(Text.literal(" ──").formatted(Formatting.DARK_GRAY)));
		src.sendFeedback(Text.literal("  " + title).formatted(Formatting.GOLD));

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

	// ── title / rank / compare / top ──────────────────────────────────────

	private static int titleCmd(CommandContext<FabricClientCommandSource> ctx, MctiersClient api, String name) {
		FabricClientCommandSource src = ctx.getSource();
		api.fetchByName(name).thenAccept(opt -> MinecraftClient.getInstance().execute(() -> {
			if (opt.isEmpty()) { notFound(src, name); return; }
			Profile p = opt.get();
			src.sendFeedback(Text.literal(p.name() + " — ").formatted(Formatting.WHITE)
				.append(Text.literal(titleForPoints(p.points())).formatted(Formatting.GOLD))
				.append(Text.literal(" (" + p.points() + " pts)").formatted(Formatting.GRAY)));
		}));
		return 1;
	}

	private static int rankCmd(CommandContext<FabricClientCommandSource> ctx, MctiersClient api, String name) {
		FabricClientCommandSource src = ctx.getSource();
		api.fetchByName(name).thenAccept(opt -> MinecraftClient.getInstance().execute(() -> {
			if (opt.isEmpty()) { notFound(src, name); return; }
			Profile p = opt.get();
			if (p.overall() <= 0L) {
				src.sendFeedback(Text.literal(p.name() + " is unranked overall.").formatted(Formatting.GRAY));
				return;
			}
			src.sendFeedback(Text.literal(p.name() + " — ").formatted(Formatting.WHITE)
				.append(Text.literal("#" + p.overall()).formatted(Formatting.AQUA, Formatting.BOLD))
				.append(Text.literal(" · " + p.points() + " pts · " + titleForPoints(p.points())).formatted(Formatting.GRAY)));
		}));
		return 1;
	}

	private static int compareCmd(CommandContext<FabricClientCommandSource> ctx, MctiersClient api, String a, String b) {
		FabricClientCommandSource src = ctx.getSource();
		api.fetchByName(a).thenCombine(api.fetchByName(b), (oa, ob) -> new Optional[] { oa, ob })
			.thenAccept(arr -> MinecraftClient.getInstance().execute(() -> {
				@SuppressWarnings("unchecked")
				Optional<Profile> opa = (Optional<Profile>) arr[0];
				@SuppressWarnings("unchecked")
				Optional<Profile> opb = (Optional<Profile>) arr[1];
				if (opa.isEmpty()) { notFound(src, a); return; }
				if (opb.isEmpty()) { notFound(src, b); return; }
				Profile pa = opa.get(), pb = opb.get();
				src.sendFeedback(Text.literal("── ")
					.append(Text.literal(pa.name()).formatted(Formatting.WHITE, Formatting.BOLD))
					.append(Text.literal(" vs ").formatted(Formatting.DARK_GRAY))
					.append(Text.literal(pb.name()).formatted(Formatting.WHITE, Formatting.BOLD))
					.append(Text.literal(" ──").formatted(Formatting.DARK_GRAY)));
				java.util.Set<String> all = new java.util.TreeSet<>();
				all.addAll(pa.rankings().keySet());
				all.addAll(pb.rankings().keySet());
				if (all.isEmpty()) {
					src.sendFeedback(Text.literal("  (neither player has ranked gamemodes)").formatted(Formatting.DARK_GRAY));
					return;
				}
				for (String slug : all) {
					Gamemode g = Gamemode.fromSlug(slug).orElse(null);
					String label = g != null ? g.displayName() : slug;
					TierRank ra = pa.rankings().get(slug);
					TierRank rb = pb.rankings().get(slug);
					MutableText line = Text.literal("  " + pad(label, 10) + " ").formatted(Formatting.GRAY);
					line.append(ra != null ? ra.asText() : Text.literal("—").formatted(Formatting.DARK_GRAY));
					line.append(Text.literal("  vs  ").formatted(Formatting.DARK_GRAY));
					line.append(rb != null ? rb.asText() : Text.literal("—").formatted(Formatting.DARK_GRAY));
					src.sendFeedback(line);
				}
			}));
		return 1;
	}

	private static int topCmd(CommandContext<FabricClientCommandSource> ctx, MctiersClient api, String gamemode, int count) {
		FabricClientCommandSource src = ctx.getSource();
		String gm = gamemode.toLowerCase(Locale.ROOT);
		api.fetchOverall(count).thenAccept(list -> MinecraftClient.getInstance().execute(() -> {
			if (list.isEmpty()) {
				src.sendError(Text.literal("[PvpSkill] couldn't fetch top players").formatted(Formatting.RED));
				return;
			}
			src.sendFeedback(Text.literal("── Top " + list.size() + " (" + gm + ") ──").formatted(Formatting.GOLD, Formatting.BOLD));
			int i = 1;
			for (Profile p : list) {
				src.sendFeedback(Text.literal("  #" + pad(String.valueOf(i++), 3)).formatted(Formatting.AQUA)
					.append(Text.literal(" " + p.name()).formatted(Formatting.WHITE))
					.append(Text.literal(" · " + p.points() + " pts").formatted(Formatting.YELLOW))
					.append(Text.literal(" · " + titleForPoints(p.points())).formatted(Formatting.GRAY)));
			}
		}));
		return 1;
	}

	// ── verify / link / unlink ────────────────────────────────────────────

	private static int verifyStart(CommandContext<FabricClientCommandSource> ctx, BackendClient backend) {
		FabricClientCommandSource src = ctx.getSource();
		ClientPlayerEntity player = MinecraftClient.getInstance().player;
		if (player == null) {
			src.sendError(Text.literal("[PvpSkill] you must be in a world"));
			return 0;
		}
		UUID uuid = player.getUuid();
		String name = player.getGameProfile().getName();
		src.sendFeedback(Text.literal("[PvpSkill] requesting verify code...").formatted(Formatting.GRAY));
		backend.verifyStart(uuid, name).thenAccept(opt -> MinecraftClient.getInstance().execute(() -> {
			if (opt.isEmpty()) {
				src.sendError(Text.literal("[PvpSkill] backend unreachable — try again later").formatted(Formatting.RED));
				return;
			}
			BackendClient.VerifyStart vs = opt.get();
			src.sendFeedback(Text.literal("[PvpSkill] verify code:").formatted(Formatting.GOLD));
			src.sendFeedback(Text.literal("  " + vs.code()).formatted(Formatting.GREEN, Formatting.BOLD));
			MutableText paste = Text.literal("/verify " + vs.code());
			paste.setStyle(Style.EMPTY.withColor(Formatting.GRAY)
				.withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, "/verify " + vs.code())));
			src.sendFeedback(Text.literal("  paste in Discord (click to copy): ").formatted(Formatting.GRAY).append(paste));
			if (!vs.inviteUrl().isEmpty()) {
				MutableText invite = Text.literal(vs.inviteUrl());
				invite.setStyle(Style.EMPTY.withColor(Formatting.AQUA).withUnderline(true)
					.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, vs.inviteUrl())));
				src.sendFeedback(Text.literal("  Discord: ").formatted(Formatting.GRAY).append(invite));
			}
			src.sendFeedback(Text.literal("  expires in " + (vs.expiresIn() / 60) + " min").formatted(Formatting.DARK_GRAY));
		}));
		return 1;
	}

	private static int linkedStatus(CommandContext<FabricClientCommandSource> ctx, BackendClient backend) {
		FabricClientCommandSource src = ctx.getSource();
		ClientPlayerEntity player = MinecraftClient.getInstance().player;
		if (player == null) {
			src.sendError(Text.literal("[PvpSkill] you must be in a world"));
			return 0;
		}
		UUID uuid = player.getUuid();
		backend.linkByUuid(uuid).thenAccept(opt -> MinecraftClient.getInstance().execute(() -> {
			if (opt.isEmpty()) {
				src.sendError(Text.literal("[PvpSkill] backend unreachable").formatted(Formatting.RED));
				return;
			}
			BackendClient.LinkStatus ls = opt.get();
			if (!ls.linked()) {
				src.sendFeedback(Text.literal("[PvpSkill] not linked. Run /pvpskill verify to link.").formatted(Formatting.YELLOW));
				return;
			}
			src.sendFeedback(Text.literal("[PvpSkill] linked to Discord ID ").formatted(Formatting.GREEN)
				.append(Text.literal(ls.discordId()).formatted(Formatting.WHITE, Formatting.BOLD)));
		}));
		return 1;
	}

	private static int unlink(CommandContext<FabricClientCommandSource> ctx, BackendClient backend) {
		FabricClientCommandSource src = ctx.getSource();
		ClientPlayerEntity player = MinecraftClient.getInstance().player;
		if (player == null) {
			src.sendError(Text.literal("[PvpSkill] you must be in a world"));
			return 0;
		}
		UUID uuid = player.getUuid();
		backend.unlink(uuid).thenAccept(opt -> MinecraftClient.getInstance().execute(() -> {
			if (opt.isEmpty()) {
				src.sendError(Text.literal("[PvpSkill] backend unreachable").formatted(Formatting.RED));
				return;
			}
			src.sendFeedback(Text.literal("[PvpSkill] unlinked.").formatted(Formatting.GREEN));
		}));
		return 1;
	}

	// ── helpers ───────────────────────────────────────────────────────────

	private static void notFound(FabricClientCommandSource src, String name) {
		src.sendError(Text.literal("[PvpSkill] no mctiers profile for '" + name + "'.").formatted(Formatting.RED));
		src.sendFeedback(Text.literal("  names are exact — e.g. 'Marlowww' (3 w's), not 'Marloww'.").formatted(Formatting.DARK_GRAY));
	}

	static String titleForPoints(int points) {
		if (points >= 400) return "Combat Grandmaster";
		if (points >= 250) return "Combat Master";
		if (points >= 100) return "Combat Ace";
		if (points >= 50) return "Combat Specialist";
		if (points >= 20) return "Combat Cadet";
		if (points >= 10) return "Combat Novice";
		return "Unranked";
	}

	private static String pad(String s, int n) {
		if (s.length() >= n) return s;
		StringBuilder sb = new StringBuilder(s);
		while (sb.length() < n) sb.append(' ');
		return sb.toString();
	}

	private static int showHelp(FabricClientCommandSource src) {
		src.sendFeedback(Text.literal("PvpSkill commands:").formatted(Formatting.GOLD, Formatting.BOLD));
		String[][] cmds = {
			{"  /pvpskill <player>",        "look up tier-list rankings"},
			{"  /tier <player>",            "alias of the above"},
			{"  /pvpskill profile <p>",     "full profile (title, points, all tiers)"},
			{"  /pvpskill title <p>",       "show combat title (Grandmaster/Master/…)"},
			{"  /pvpskill rank <p>",        "overall leaderboard position"},
			{"  /pvpskill top <gm> [N]",    "show top N players (default 10)"},
			{"  /pvpskill compare <a> <b>", "side-by-side tier comparison"},
			{"  /pvpskill verify",          "link your Discord account"},
			{"  /pvpskill linked",          "show your linked Discord account"},
			{"  /pvpskill unlink",          "remove your Discord link"},
			{"  /pvpskill discord",         "join the Discord server"},
			{"  /pvpskill gamemode <id>",   "set gamemode shown in tab list"},
			{"  /pvpskill config",          "open the config screen"},
			{"  /pvpskill reload",          "clear cached tier data"},
		};
		for (String[] c : cmds) {
			src.sendFeedback(Text.literal(pad(c[0], 30)).formatted(Formatting.GRAY)
				.append(Text.literal(" - " + c[1]).formatted(Formatting.WHITE)));
		}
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

	private static SuggestionProvider<FabricClientCommandSource> topGamemodeSuggestions() {
		return (ctx, builder) -> {
			String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
			if ("overall".startsWith(remaining)) builder.suggest("overall");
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
