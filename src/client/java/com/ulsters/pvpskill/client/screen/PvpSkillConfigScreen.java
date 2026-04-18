package com.ulsters.pvpskill.client.screen;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.data.Gamemode;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * A simple, vanilla-widget config screen. Designed to work without Cloth Config so ModMenu
 * remains the only extra dependency needed for a GUI.
 */
public class PvpSkillConfigScreen extends Screen {
	private final Screen parent;
	private final PvpSkillConfig config;

	public PvpSkillConfigScreen(Screen parent) {
		super(Text.literal("PvpSkill Configuration"));
		this.parent = parent;
		this.config = PvpSkillClient.config();
	}

	@Override
	protected void init() {
		int centerX = this.width / 2;
		int col1 = centerX - 205;
		int col2 = centerX + 5;
		int rowH = 24;
		int rowTop = 40;
		int w = 200;

		// Row 0 — gamemode picker, tab-list toggle
		addDrawableChild(CyclingButtonWidget.<Gamemode>builder(g -> Text.literal(g.displayName()))
			.values(Gamemode.values())
			.initially(config.displayGamemode)
			.build(col1, rowTop, w, 20, Text.literal("Display gamemode"),
				(btn, value) -> { config.displayGamemode = value; PvpSkillClient.onConfigChanged(); }));

		addDrawableChild(CyclingButtonWidget.onOffBuilder(config.showTabListBadges)
			.build(col2, rowTop, w, 20, Text.literal("Tab-list badges"),
				(btn, value) -> { config.showTabListBadges = value; PvpSkillClient.onConfigChanged(); }));

		// Row 1 — own HUD toggle, HUD position (combined X/Y slider as one button cycling corners is overkill; just show toggle)
		addDrawableChild(CyclingButtonWidget.onOffBuilder(config.showOwnHudBadge)
			.build(col1, rowTop + rowH, w, 20, Text.literal("Own HUD badge"),
				(btn, value) -> { config.showOwnHudBadge = value; PvpSkillClient.onConfigChanged(); }));

		// Row 2 — entity render distance slider (warn >128, cap 256)
		addDrawableChild(new ChunkSlider(col1, rowTop + rowH * 2, w * 2 + 10, 20, config));

		// Row 3/4 — held item offsets (main hand)
		addDrawableChild(new PixelSlider(col1, rowTop + rowH * 3, w, 20, "Main hand X",
			() -> config.mainHandOffsetX, v -> { config.mainHandOffsetX = v; PvpSkillClient.onConfigChanged(); }));
		addDrawableChild(new PixelSlider(col2, rowTop + rowH * 3, w, 20, "Main hand Y",
			() -> config.mainHandOffsetY, v -> { config.mainHandOffsetY = v; PvpSkillClient.onConfigChanged(); }));
		addDrawableChild(new PixelSlider(col1, rowTop + rowH * 4, w, 20, "Main hand Z",
			() -> config.mainHandOffsetZ, v -> { config.mainHandOffsetZ = v; PvpSkillClient.onConfigChanged(); }));
		addDrawableChild(new PixelSlider(col2, rowTop + rowH * 4, w, 20, "Off hand X",
			() -> config.offHandOffsetX, v -> { config.offHandOffsetX = v; PvpSkillClient.onConfigChanged(); }));
		addDrawableChild(new PixelSlider(col1, rowTop + rowH * 5, w, 20, "Off hand Y",
			() -> config.offHandOffsetY, v -> { config.offHandOffsetY = v; PvpSkillClient.onConfigChanged(); }));
		addDrawableChild(new PixelSlider(col2, rowTop + rowH * 5, w, 20, "Off hand Z",
			() -> config.offHandOffsetZ, v -> { config.offHandOffsetZ = v; PvpSkillClient.onConfigChanged(); }));

		// Bottom buttons
		addDrawableChild(ButtonWidget.builder(Text.literal("Reset held-item offsets"), btn -> {
			config.mainHandOffsetX = 0; config.mainHandOffsetY = 0; config.mainHandOffsetZ = 0;
			config.offHandOffsetX = 0; config.offHandOffsetY = 0; config.offHandOffsetZ = 0;
			PvpSkillClient.onConfigChanged();
			clearAndInit();
		}).dimensions(col1, this.height - 28, w, 20).build());

		addDrawableChild(ButtonWidget.builder(Text.literal("Done"), btn -> close())
			.dimensions(col2, this.height - 28, w, 20).build());
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta);
		ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFFFF);

		// Performance warning for entity distance
		int chunks = config.entityRenderDistanceChunks;
		if (chunks > PvpSkillConfig.ENTITY_DISTANCE_SOFT_WARN_CHUNKS) {
			Text warn = Text.literal("⚠ " + chunks + " chunks: great for PvP awareness, but heavy on FPS / CPU.")
				.formatted(Formatting.GOLD);
			ctx.drawCenteredTextWithShadow(this.textRenderer, warn, this.width / 2, 40 + 24 * 2 + 22, 0xFFFFAA00);
		} else if (chunks == 0) {
			Text note = Text.literal("0 = vanilla entity render distance (recommended for potato PCs)")
				.formatted(Formatting.DARK_GRAY);
			ctx.drawCenteredTextWithShadow(this.textRenderer, note, this.width / 2, 40 + 24 * 2 + 22, 0xFF888888);
		}
	}

	@Override
	public void close() {
		config.save();
		this.client.setScreen(parent);
	}

	// ---- helper widgets ----

	private static final class ChunkSlider extends SliderWidget {
		private final PvpSkillConfig config;

		ChunkSlider(int x, int y, int width, int height, PvpSkillConfig config) {
			super(x, y, width, height, Text.empty(),
				config.entityRenderDistanceChunks / (double) PvpSkillConfig.ENTITY_DISTANCE_HARD_CAP_CHUNKS);
			this.config = config;
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			int chunks = (int) Math.round(value * PvpSkillConfig.ENTITY_DISTANCE_HARD_CAP_CHUNKS);
			setMessage(Text.literal("Entity render distance: " + (chunks == 0 ? "vanilla" : chunks + " chunks")));
		}

		@Override
		protected void applyValue() {
			int chunks = (int) Math.round(value * PvpSkillConfig.ENTITY_DISTANCE_HARD_CAP_CHUNKS);
			config.entityRenderDistanceChunks = chunks;
			PvpSkillClient.onConfigChanged();
		}
	}

	private static final class PixelSlider extends SliderWidget {
		private static final float RANGE = 6.0f; // ±6 pixels feels right for hand-tuning
		private final String label;
		private final java.util.function.Supplier<Float> getter;
		private final java.util.function.Consumer<Float> setter;

		PixelSlider(int x, int y, int width, int height, String label,
		            java.util.function.Supplier<Float> getter,
		            java.util.function.Consumer<Float> setter) {
			super(x, y, width, height, Text.empty(), (getter.get() + RANGE) / (2 * RANGE));
			this.label = label;
			this.getter = getter;
			this.setter = setter;
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			float v = (float) (value * 2 * RANGE - RANGE);
			setMessage(Text.literal(String.format("%s: %+.2f px", label, v)));
		}

		@Override
		protected void applyValue() {
			float v = (float) (value * 2 * RANGE - RANGE);
			setter.accept(v);
		}
	}
}
