package com.ulsters.pvpskill.client.screen;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.data.Gamemode;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A vanilla-widget config screen with category tabs at the top. Designed to look at
 * home next to Sodium / Reese's Sodium Options without depending on either.
 */
public class PvpSkillConfigScreen extends Screen {
	private final Screen parent;
	private final PvpSkillConfig config;

	private Category current = Category.TIER;
	private final List<ClickableWidget> dynamicWidgets = new ArrayList<>();

	private enum Category {
		TIER("Tier list"),
		HELD("Held item"),
		HUD("HUD"),
		RENDER("Render"),
		INPUT("Input");

		final String label;
		Category(String l) { this.label = l; }
	}

	public PvpSkillConfigScreen(Screen parent) {
		super(Text.literal("PvpSkill"));
		this.parent = parent;
		this.config = PvpSkillClient.config();
	}

	@Override
	protected void init() {
		// Top tabs
		int tabW = 84;
		int tabH = 18;
		int totalW = tabW * Category.values().length + 4 * (Category.values().length - 1);
		int x = (this.width - totalW) / 2;
		for (Category c : Category.values()) {
			final Category target = c;
			ButtonWidget btn = ButtonWidget.builder(Text.literal(c.label).formatted(c == current ? Formatting.GREEN : Formatting.WHITE),
				b -> { current = target; clearAndInit(); })
				.dimensions(x, 30, tabW, tabH).build();
			addDrawableChild(btn);
			x += tabW + 4;
		}

		// Bottom buttons
		addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
			.dimensions(this.width / 2 - 100, this.height - 28, 200, 20).build());

		// Category-specific widgets
		dynamicWidgets.clear();
		switch (current) {
			case TIER -> buildTierTab();
			case HELD -> buildHeldTab();
			case HUD -> buildHudTab();
			case RENDER -> buildRenderTab();
			case INPUT -> buildInputTab();
		}
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta);
		ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFFFF);

		if (current == Category.RENDER) {
			int chunks = config.entityRenderDistanceChunks;
			Text note;
			int color;
			if (chunks > PvpSkillConfig.ENTITY_DISTANCE_SOFT_WARN_CHUNKS) {
				note = Text.literal("⚠ " + chunks + " chunks: great for PvP awareness, hurts FPS / CPU.").formatted(Formatting.GOLD);
				color = 0xFFFFAA00;
			} else if (chunks == 0) {
				note = Text.literal("0 = vanilla entity render distance").formatted(Formatting.DARK_GRAY);
				color = 0xFF888888;
			} else {
				note = Text.literal("Capped at " + PvpSkillConfig.ENTITY_DISTANCE_HARD_CAP_CHUNKS + " chunks (hard cull beyond)").formatted(Formatting.GRAY);
				color = 0xFFAAAAAA;
			}
			ctx.drawCenteredTextWithShadow(this.textRenderer, note, this.width / 2, this.height - 50, color);
		}
	}

	@Override
	public void close() {
		config.save();
		this.client.setScreen(parent);
	}

	// ───────────── tabs ─────────────

	private void buildTierTab() {
		int top = 60;
		int rowH = 24;
		int col1 = this.width / 2 - 205;
		int col2 = this.width / 2 + 5;
		int w = 200;

		add(CyclingButtonWidget.<Gamemode>builder(g -> Text.literal(g.displayName()))
			.values(Gamemode.values())
			.initially(config.displayGamemode)
			.build(col1, top, w, 20, Text.literal("Display gamemode"),
				(b, v) -> { config.displayGamemode = v; PvpSkillClient.onConfigChanged(); }));
		add(CyclingButtonWidget.onOffBuilder(config.showTabListBadges)
			.build(col2, top, w, 20, Text.literal("Tab-list badges"),
				(b, v) -> { config.showTabListBadges = v; PvpSkillClient.onConfigChanged(); }));
		add(CyclingButtonWidget.onOffBuilder(config.showOwnHudBadge)
			.build(col1, top + rowH, w, 20, Text.literal("Own HUD badge"),
				(b, v) -> { config.showOwnHudBadge = v; PvpSkillClient.onConfigChanged(); }));
	}

	private void buildHeldTab() {
		int top = 60;
		int rowH = 22;
		int col1 = this.width / 2 - 205;
		int col2 = this.width / 2 + 5;
		int w = 200;

		add(label(col1, top, w, "Main hand · position (px)"));
		add(label(col2, top, w, "Off hand · position (px)"));
		addPxSlider(col1, top + rowH,     w, "Main X", () -> config.mainHandOffsetX, v -> config.mainHandOffsetX = v);
		addPxSlider(col2, top + rowH,     w, "Off X",  () -> config.offHandOffsetX,  v -> config.offHandOffsetX = v);
		addPxSlider(col1, top + rowH * 2, w, "Main Y", () -> config.mainHandOffsetY, v -> config.mainHandOffsetY = v);
		addPxSlider(col2, top + rowH * 2, w, "Off Y",  () -> config.offHandOffsetY,  v -> config.offHandOffsetY = v);
		addPxSlider(col1, top + rowH * 3, w, "Main Z", () -> config.mainHandOffsetZ, v -> config.mainHandOffsetZ = v);
		addPxSlider(col2, top + rowH * 3, w, "Off Z",  () -> config.offHandOffsetZ,  v -> config.offHandOffsetZ = v);

		add(label(col1, top + rowH * 4 + 4, w, "Main hand · scale"));
		add(label(col2, top + rowH * 4 + 4, w, "Off hand · scale"));
		addScaleSlider(col1, top + rowH * 5 + 4, w / 3 - 2, "X", () -> config.mainHandScaleX, v -> config.mainHandScaleX = v);
		addScaleSlider(col1 + w / 3, top + rowH * 5 + 4, w / 3 - 2, "Y", () -> config.mainHandScaleY, v -> config.mainHandScaleY = v);
		addScaleSlider(col1 + 2 * (w / 3), top + rowH * 5 + 4, w / 3 - 2, "Z", () -> config.mainHandScaleZ, v -> config.mainHandScaleZ = v);
		addScaleSlider(col2, top + rowH * 5 + 4, w / 3 - 2, "X", () -> config.offHandScaleX, v -> config.offHandScaleX = v);
		addScaleSlider(col2 + w / 3, top + rowH * 5 + 4, w / 3 - 2, "Y", () -> config.offHandScaleY, v -> config.offHandScaleY = v);
		addScaleSlider(col2 + 2 * (w / 3), top + rowH * 5 + 4, w / 3 - 2, "Z", () -> config.offHandScaleZ, v -> config.offHandScaleZ = v);

		add(label(col1, top + rowH * 6 + 8, w, "Main hand · rotation (°)"));
		add(label(col2, top + rowH * 6 + 8, w, "Off hand · rotation (°)"));
		addRotSlider(col1, top + rowH * 7 + 8, w / 3 - 2, "X", () -> config.mainHandRotX, v -> config.mainHandRotX = v);
		addRotSlider(col1 + w / 3, top + rowH * 7 + 8, w / 3 - 2, "Y", () -> config.mainHandRotY, v -> config.mainHandRotY = v);
		addRotSlider(col1 + 2 * (w / 3), top + rowH * 7 + 8, w / 3 - 2, "Z", () -> config.mainHandRotZ, v -> config.mainHandRotZ = v);
		addRotSlider(col2, top + rowH * 7 + 8, w / 3 - 2, "X", () -> config.offHandRotX, v -> config.offHandRotX = v);
		addRotSlider(col2 + w / 3, top + rowH * 7 + 8, w / 3 - 2, "Y", () -> config.offHandRotY, v -> config.offHandRotY = v);
		addRotSlider(col2 + 2 * (w / 3), top + rowH * 7 + 8, w / 3 - 2, "Z", () -> config.offHandRotZ, v -> config.offHandRotZ = v);

		add(ButtonWidget.builder(Text.literal("Reset all held-item transforms"), b -> {
			config.mainHandOffsetX = config.mainHandOffsetY = config.mainHandOffsetZ = 0;
			config.offHandOffsetX = config.offHandOffsetY = config.offHandOffsetZ = 0;
			config.mainHandScaleX = config.mainHandScaleY = config.mainHandScaleZ = 1;
			config.offHandScaleX = config.offHandScaleY = config.offHandScaleZ = 1;
			config.mainHandRotX = config.mainHandRotY = config.mainHandRotZ = 0;
			config.offHandRotX = config.offHandRotY = config.offHandRotZ = 0;
			PvpSkillClient.onConfigChanged();
			clearAndInit();
		}).dimensions(this.width / 2 - 150, this.height - 56, 300, 20).build());
	}

	private void buildHudTab() {
		int top = 60;
		int rowH = 22;
		int col1 = this.width / 2 - 205;
		int col2 = this.width / 2 + 5;
		int w = 200;

		add(toggleHud(col1, top,             w, "CPS",         config.cpsHud));
		add(toggleHud(col2, top,             w, "Ping",        config.pingHud));
		add(toggleHud(col1, top + rowH,      w, "Coordinates", config.coordsHud));
		add(toggleHud(col2, top + rowH,      w, "Reach",       config.reachHud));
		add(toggleHud(col1, top + rowH * 2,  w, "Combo",       config.comboHud));
		add(toggleHud(col2, top + rowH * 2,  w, "Armor",       config.armorHud));
		add(toggleHud(col1, top + rowH * 3,  w, "Potions",     config.potionHud));
		add(toggleHud(col2, top + rowH * 3,  w, "Keystrokes",  config.keystrokesHud));

		add(CyclingButtonWidget.onOffBuilder(config.hitMarker)
			.build(col1, top + rowH * 4, w, 20, Text.literal("Hit marker"),
				(b, v) -> { config.hitMarker = v; PvpSkillClient.onConfigChanged(); }));
	}

	private void buildRenderTab() {
		int top = 60;
		int rowH = 24;
		int col1 = this.width / 2 - 205;
		int col2 = this.width / 2 + 5;
		int w = 200;

		add(new ChunkSlider(col1, top, w * 2 + 10, 20, config));
		add(CyclingButtonWidget.onOffBuilder(config.noHurtCamera)
			.build(col1, top + rowH, w, 20, Text.literal("No hurt camera"),
				(b, v) -> { config.noHurtCamera = v; PvpSkillClient.onConfigChanged(); }));
		add(CyclingButtonWidget.onOffBuilder(config.noSprintFov)
			.build(col2, top + rowH, w, 20, Text.literal("No sprint FOV change"),
				(b, v) -> { config.noSprintFov = v; PvpSkillClient.onConfigChanged(); }));

		// Damage tint strength slider
		add(new RangeSlider(col1, top + rowH * 2, w, 20, "Damage tint", 0f, 4f, 0.05f,
			() -> config.damageTintStrength, v -> config.damageTintStrength = v, "%.2fx"));
		add(new RangeSlider(col2, top + rowH * 2, w, 20, "Crosshair scale", 0.25f, 4f, 0.05f,
			() -> config.crosshairScale, v -> config.crosshairScale = v, "%.2fx"));
	}

	private void buildInputTab() {
		int top = 60;
		int rowH = 24;
		int col1 = this.width / 2 - 205;
		int col2 = this.width / 2 + 5;
		int w = 200;

		add(CyclingButtonWidget.<PvpSkillConfig.SprintMode>builder(m -> Text.literal(m.name()))
			.values(PvpSkillConfig.SprintMode.values())
			.initially(config.sprintMode)
			.build(col1, top, w, 20, Text.literal("Sprint mode"),
				(b, v) -> { config.sprintMode = v; PvpSkillClient.onConfigChanged(); }));
		add(CyclingButtonWidget.<PvpSkillConfig.SneakMode>builder(m -> Text.literal(m.name()))
			.values(PvpSkillConfig.SneakMode.values())
			.initially(config.sneakMode)
			.build(col2, top, w, 20, Text.literal("Sneak mode"),
				(b, v) -> { config.sneakMode = v; PvpSkillClient.onConfigChanged(); }));

		add(new IntSlider(col1, top + rowH, w, 20, "Quick-swap slot", 1, 9,
			() -> config.quickSwapSlot, v -> config.quickSwapSlot = v));

		add(label(col1, top + rowH * 2 + 4, w * 2 + 10, "Keybinds: configure under Options → Controls → PvpSkill"));
	}

	// ───────────── helpers ─────────────

	private void add(ClickableWidget w) {
		dynamicWidgets.add(w);
		addDrawableChild(w);
	}

	private void addPxSlider(int x, int y, int w, String label, Supplier<Float> get, Consumer<Float> set) {
		add(new RangeSlider(x, y, w, 20, label, -16f, 16f, 0.25f, get, v -> { set.accept(v); PvpSkillClient.onConfigChanged(); }, "%+.2f"));
	}

	private void addScaleSlider(int x, int y, int w, String label, Supplier<Float> get, Consumer<Float> set) {
		add(new RangeSlider(x, y, w, 20, label, 0.1f, 4f, 0.05f, get, v -> { set.accept(v); PvpSkillClient.onConfigChanged(); }, "%.2f"));
	}

	private void addRotSlider(int x, int y, int w, String label, Supplier<Float> get, Consumer<Float> set) {
		add(new RangeSlider(x, y, w, 20, label, -180f, 180f, 1f, get, v -> { set.accept(v); PvpSkillClient.onConfigChanged(); }, "%+.0f°"));
	}

	private CyclingButtonWidget<Boolean> toggleHud(int x, int y, int w, String label, PvpSkillConfig.HudPos pos) {
		return CyclingButtonWidget.onOffBuilder(pos.enabled)
			.build(x, y, w, 20, Text.literal(label),
				(b, v) -> { pos.enabled = v; PvpSkillClient.onConfigChanged(); });
	}

	private static ButtonWidget label(int x, int y, int w, String text) {
		ButtonWidget btn = ButtonWidget.builder(Text.literal(text).formatted(Formatting.GRAY), b -> {})
			.dimensions(x, y, w, 14).build();
		btn.active = false;
		return btn;
	}

	// ───────────── widgets ─────────────

	private static final class ChunkSlider extends SliderWidget {
		private final PvpSkillConfig config;

		ChunkSlider(int x, int y, int width, int height, PvpSkillConfig config) {
			super(x, y, width, height, Text.empty(),
				config.entityRenderDistanceChunks / (double) PvpSkillConfig.ENTITY_DISTANCE_HARD_CAP_CHUNKS);
			this.config = config;
			updateMessage();
		}

		@Override protected void updateMessage() {
			int chunks = (int) Math.round(value * PvpSkillConfig.ENTITY_DISTANCE_HARD_CAP_CHUNKS);
			setMessage(Text.literal("Entity render distance: " + (chunks == 0 ? "vanilla" : chunks + " chunks")));
		}

		@Override protected void applyValue() {
			int chunks = (int) Math.round(value * PvpSkillConfig.ENTITY_DISTANCE_HARD_CAP_CHUNKS);
			config.entityRenderDistanceChunks = chunks;
			PvpSkillClient.onConfigChanged();
		}
	}

	private static final class RangeSlider extends SliderWidget {
		private final String label;
		private final float min, max, step;
		private final Supplier<Float> get;
		private final Consumer<Float> set;
		private final String fmt;

		RangeSlider(int x, int y, int w, int h, String label, float min, float max, float step,
		            Supplier<Float> get, Consumer<Float> set, String fmt) {
			super(x, y, w, h, Text.empty(), Math.max(0, Math.min(1, (get.get() - min) / (max - min))));
			this.label = label; this.min = min; this.max = max; this.step = step;
			this.get = get; this.set = set; this.fmt = fmt;
			updateMessage();
		}

		private float current() {
			float raw = (float) (min + value * (max - min));
			return Math.round(raw / step) * step;
		}

		@Override protected void updateMessage() {
			setMessage(Text.literal(label + ": " + String.format(fmt, current())));
		}

		@Override protected void applyValue() {
			set.accept(current());
		}
	}

	private static final class IntSlider extends SliderWidget {
		private final String label;
		private final int min, max;
		private final Supplier<Integer> get;
		private final Consumer<Integer> set;

		IntSlider(int x, int y, int w, int h, String label, int min, int max, Supplier<Integer> get, Consumer<Integer> set) {
			super(x, y, w, h, Text.empty(), (get.get() - min) / (double) (max - min));
			this.label = label; this.min = min; this.max = max; this.get = get; this.set = set;
			updateMessage();
		}

		private int current() {
			return (int) Math.round(min + value * (max - min));
		}

		@Override protected void updateMessage() {
			setMessage(Text.literal(label + ": " + current()));
		}

		@Override protected void applyValue() {
			set.accept(current());
			PvpSkillClient.onConfigChanged();
		}
	}
}
