package com.ulsters.pvpskill.client.screen;

import com.ulsters.pvpskill.client.PvpSkillClient;
import com.ulsters.pvpskill.client.config.PvpSkillConfig;
import com.ulsters.pvpskill.data.Gamemode;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

@Environment(EnvType.CLIENT)
public class PvpSkillConfigScreen
extends Screen {
    private final Screen parent;
    private final PvpSkillConfig config;
    private Category current = Category.TIER;
    private final List<ClickableWidget> dynamicWidgets = new ArrayList<ClickableWidget>();

    public PvpSkillConfigScreen(Screen parent) {
        super(Text.literal("PvpSkill"));
        this.parent = parent;
        this.config = PvpSkillClient.config();
    }

    protected void init() {
        int tabW = 84;
        int tabH = 18;
        int totalW = tabW * Category.values().length + 4 * (Category.values().length - 1);
        int x = (this.width - totalW) / 2;
        Category[] categoryArray = Category.values();
        int n = categoryArray.length;
        for (int i = 0; i < n; ++i) {
            Category c;
            Category target = c = categoryArray[i];
            ButtonWidget btn = ButtonWidget.builder(Text.literal(c.label).formatted(c == this.current ? Formatting.GREEN : Formatting.WHITE), b -> {
                this.current = target;
                this.clearAndInit();
            }).dimensions(x, 30, tabW, tabH).build();
            this.addDrawableChild(btn);
            x += tabW + 4;
        }
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> this.close()).dimensions(this.width / 2 - 100, this.height - 28, 200, 20).build());
        this.dynamicWidgets.clear();
        switch (this.current.ordinal()) {
            case 0: {
                this.buildTierTab();
                break;
            }
            case 1: {
                this.buildHeldTab();
                break;
            }
            case 2: {
                this.buildHudTab();
                break;
            }
            case 3: {
                this.buildRenderTab();
                break;
            }
            case 4: {
                this.buildInputTab();
            }
        }
    }

    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, -1);
        if (this.current == Category.RENDER) {
            int color;
            MutableText note;
            int chunks = this.config.entityRenderDistanceChunks;
            if (chunks > 128) {
                note = Text.literal(("\u26a0 " + chunks + " chunks: great for PvP awareness, hurts FPS / CPU.")).formatted(Formatting.GOLD);
                color = -22016;
            } else if (chunks == 0) {
                note = Text.literal("0 = vanilla entity render distance").formatted(Formatting.DARK_GRAY);
                color = -7829368;
            } else {
                note = Text.literal("Capped at 256 chunks (hard cull beyond)").formatted(Formatting.GRAY);
                color = -5592406;
            }
            context.drawCenteredTextWithShadow(this.textRenderer, note, this.width / 2, this.height - 50, color);
        }
    }

    public void close() {
        this.config.save();
        this.client.setScreen(this.parent);
    }

    private void buildTierTab() {
        int top = 60;
        int rowH = 24;
        int col1 = this.width / 2 - 205;
        int col2 = this.width / 2 + 5;
        int w = 200;
        this.add(CyclingButtonWidget.builder((Gamemode g) -> Text.literal(g.displayName())).values(Gamemode.values()).initially(this.config.displayGamemode).build(col1, top, w, 20, Text.literal("Display gamemode"), (b, v) -> {
            this.config.displayGamemode = v;
            PvpSkillClient.onConfigChanged();
        }));
        this.add(CyclingButtonWidget.onOffBuilder((boolean)this.config.showTabListBadges).build(col2, top, w, 20, Text.literal("Tab-list badges"), (b, v) -> {
            this.config.showTabListBadges = v;
            PvpSkillClient.onConfigChanged();
        }));
        this.add(CyclingButtonWidget.onOffBuilder((boolean)this.config.showOwnHudBadge).build(col1, top + rowH, w, 20, Text.literal("Own HUD badge"), (b, v) -> {
            this.config.showOwnHudBadge = v;
            PvpSkillClient.onConfigChanged();
        }));
    }

    private void buildHeldTab() {
        int top = 60;
        int rowH = 22;
        int col1 = this.width / 2 - 205;
        int col2 = this.width / 2 + 5;
        int w = 200;
        this.add(PvpSkillConfigScreen.label(col1, top, w, "Main hand \u00b7 position (px)"));
        this.add(PvpSkillConfigScreen.label(col2, top, w, "Off hand \u00b7 position (px)"));
        this.addPxSlider(col1, top + rowH, w, "Main X", () -> Float.valueOf(this.config.mainHandOffsetX), v -> {
            this.config.mainHandOffsetX = v.floatValue();
        });
        this.addPxSlider(col2, top + rowH, w, "Off X", () -> Float.valueOf(this.config.offHandOffsetX), v -> {
            this.config.offHandOffsetX = v.floatValue();
        });
        this.addPxSlider(col1, top + rowH * 2, w, "Main Y", () -> Float.valueOf(this.config.mainHandOffsetY), v -> {
            this.config.mainHandOffsetY = v.floatValue();
        });
        this.addPxSlider(col2, top + rowH * 2, w, "Off Y", () -> Float.valueOf(this.config.offHandOffsetY), v -> {
            this.config.offHandOffsetY = v.floatValue();
        });
        this.addPxSlider(col1, top + rowH * 3, w, "Main Z", () -> Float.valueOf(this.config.mainHandOffsetZ), v -> {
            this.config.mainHandOffsetZ = v.floatValue();
        });
        this.addPxSlider(col2, top + rowH * 3, w, "Off Z", () -> Float.valueOf(this.config.offHandOffsetZ), v -> {
            this.config.offHandOffsetZ = v.floatValue();
        });
        this.add(PvpSkillConfigScreen.label(col1, top + rowH * 4 + 4, w, "Main hand \u00b7 scale"));
        this.add(PvpSkillConfigScreen.label(col2, top + rowH * 4 + 4, w, "Off hand \u00b7 scale"));
        this.addScaleSlider(col1, top + rowH * 5 + 4, w / 3 - 2, "X", () -> Float.valueOf(this.config.mainHandScaleX), v -> {
            this.config.mainHandScaleX = v.floatValue();
        });
        this.addScaleSlider(col1 + w / 3, top + rowH * 5 + 4, w / 3 - 2, "Y", () -> Float.valueOf(this.config.mainHandScaleY), v -> {
            this.config.mainHandScaleY = v.floatValue();
        });
        this.addScaleSlider(col1 + 2 * (w / 3), top + rowH * 5 + 4, w / 3 - 2, "Z", () -> Float.valueOf(this.config.mainHandScaleZ), v -> {
            this.config.mainHandScaleZ = v.floatValue();
        });
        this.addScaleSlider(col2, top + rowH * 5 + 4, w / 3 - 2, "X", () -> Float.valueOf(this.config.offHandScaleX), v -> {
            this.config.offHandScaleX = v.floatValue();
        });
        this.addScaleSlider(col2 + w / 3, top + rowH * 5 + 4, w / 3 - 2, "Y", () -> Float.valueOf(this.config.offHandScaleY), v -> {
            this.config.offHandScaleY = v.floatValue();
        });
        this.addScaleSlider(col2 + 2 * (w / 3), top + rowH * 5 + 4, w / 3 - 2, "Z", () -> Float.valueOf(this.config.offHandScaleZ), v -> {
            this.config.offHandScaleZ = v.floatValue();
        });
        this.add(PvpSkillConfigScreen.label(col1, top + rowH * 6 + 8, w, "Main hand \u00b7 rotation (\u00b0)"));
        this.add(PvpSkillConfigScreen.label(col2, top + rowH * 6 + 8, w, "Off hand \u00b7 rotation (\u00b0)"));
        this.addRotSlider(col1, top + rowH * 7 + 8, w / 3 - 2, "X", () -> Float.valueOf(this.config.mainHandRotX), v -> {
            this.config.mainHandRotX = v.floatValue();
        });
        this.addRotSlider(col1 + w / 3, top + rowH * 7 + 8, w / 3 - 2, "Y", () -> Float.valueOf(this.config.mainHandRotY), v -> {
            this.config.mainHandRotY = v.floatValue();
        });
        this.addRotSlider(col1 + 2 * (w / 3), top + rowH * 7 + 8, w / 3 - 2, "Z", () -> Float.valueOf(this.config.mainHandRotZ), v -> {
            this.config.mainHandRotZ = v.floatValue();
        });
        this.addRotSlider(col2, top + rowH * 7 + 8, w / 3 - 2, "X", () -> Float.valueOf(this.config.offHandRotX), v -> {
            this.config.offHandRotX = v.floatValue();
        });
        this.addRotSlider(col2 + w / 3, top + rowH * 7 + 8, w / 3 - 2, "Y", () -> Float.valueOf(this.config.offHandRotY), v -> {
            this.config.offHandRotY = v.floatValue();
        });
        this.addRotSlider(col2 + 2 * (w / 3), top + rowH * 7 + 8, w / 3 - 2, "Z", () -> Float.valueOf(this.config.offHandRotZ), v -> {
            this.config.offHandRotZ = v.floatValue();
        });
        this.add(ButtonWidget.builder(Text.literal("Reset all held-item transforms"), b -> {
            this.config.mainHandOffsetZ = 0.0f;
            this.config.mainHandOffsetY = 0.0f;
            this.config.mainHandOffsetX = 0.0f;
            this.config.offHandOffsetZ = 0.0f;
            this.config.offHandOffsetY = 0.0f;
            this.config.offHandOffsetX = 0.0f;
            this.config.mainHandScaleZ = 1.0f;
            this.config.mainHandScaleY = 1.0f;
            this.config.mainHandScaleX = 1.0f;
            this.config.offHandScaleZ = 1.0f;
            this.config.offHandScaleY = 1.0f;
            this.config.offHandScaleX = 1.0f;
            this.config.mainHandRotZ = 0.0f;
            this.config.mainHandRotY = 0.0f;
            this.config.mainHandRotX = 0.0f;
            this.config.offHandRotZ = 0.0f;
            this.config.offHandRotY = 0.0f;
            this.config.offHandRotX = 0.0f;
            PvpSkillClient.onConfigChanged();
            this.clearAndInit();
        }).dimensions(this.width / 2 - 150, this.height - 56, 300, 20).build());
    }

    private void buildHudTab() {
        int top = 60;
        int rowH = 22;
        int col1 = this.width / 2 - 205;
        int col2 = this.width / 2 + 5;
        int w = 200;
        this.add(this.toggleHud(col1, top, w, "CPS", this.config.cpsHud));
        this.add(this.toggleHud(col2, top, w, "Ping", this.config.pingHud));
        this.add(this.toggleHud(col1, top + rowH, w, "Coordinates", this.config.coordsHud));
        this.add(this.toggleHud(col2, top + rowH, w, "Reach", this.config.reachHud));
        this.add(this.toggleHud(col1, top + rowH * 2, w, "Combo", this.config.comboHud));
        this.add(this.toggleHud(col2, top + rowH * 2, w, "Armor", this.config.armorHud));
        this.add(this.toggleHud(col1, top + rowH * 3, w, "Potions", this.config.potionHud));
        this.add(this.toggleHud(col2, top + rowH * 3, w, "Keystrokes", this.config.keystrokesHud));
        this.add(CyclingButtonWidget.onOffBuilder((boolean)this.config.hitMarker).build(col1, top + rowH * 4, w, 20, Text.literal("Hit marker"), (b, v) -> {
            this.config.hitMarker = v;
            PvpSkillClient.onConfigChanged();
        }));
    }

    private void buildRenderTab() {
        int top = 60;
        int rowH = 24;
        int col1 = this.width / 2 - 205;
        int col2 = this.width / 2 + 5;
        int w = 200;
        this.add(new ChunkSlider(col1, top, w * 2 + 10, 20, this.config));
        this.add(CyclingButtonWidget.onOffBuilder((boolean)this.config.noHurtCamera).build(col1, top + rowH, w, 20, Text.literal("No hurt camera"), (b, v) -> {
            this.config.noHurtCamera = v;
            PvpSkillClient.onConfigChanged();
        }));
        this.add(CyclingButtonWidget.onOffBuilder((boolean)this.config.noSprintFov).build(col2, top + rowH, w, 20, Text.literal("No sprint FOV change"), (b, v) -> {
            this.config.noSprintFov = v;
            PvpSkillClient.onConfigChanged();
        }));
        this.add(new RangeSlider(col1, top + rowH * 2, w, 20, "Damage tint", 0.0f, 4.0f, 0.05f, () -> Float.valueOf(this.config.damageTintStrength), v -> {
            this.config.damageTintStrength = v.floatValue();
        }, "%.2fx"));
        this.add(new RangeSlider(col2, top + rowH * 2, w, 20, "Crosshair scale", 0.25f, 4.0f, 0.05f, () -> Float.valueOf(this.config.crosshairScale), v -> {
            this.config.crosshairScale = v.floatValue();
        }, "%.2fx"));
    }

    private void buildInputTab() {
        int top = 60;
        int rowH = 24;
        int col1 = this.width / 2 - 205;
        int col2 = this.width / 2 + 5;
        int w = 200;
        this.add(CyclingButtonWidget.builder((PvpSkillConfig.SprintMode m) -> Text.literal(m.name())).values(PvpSkillConfig.SprintMode.values()).initially(this.config.sprintMode).build(col1, top, w, 20, Text.literal("Sprint mode"), (b, v) -> {
            this.config.sprintMode = v;
            PvpSkillClient.onConfigChanged();
        }));
        this.add(CyclingButtonWidget.builder((PvpSkillConfig.SneakMode m) -> Text.literal(m.name())).values(PvpSkillConfig.SneakMode.values()).initially(this.config.sneakMode).build(col2, top, w, 20, Text.literal("Sneak mode"), (b, v) -> {
            this.config.sneakMode = v;
            PvpSkillClient.onConfigChanged();
        }));
        this.add(new IntSlider(col1, top + rowH, w, 20, "Quick-swap slot", 1, 9, () -> this.config.quickSwapSlot, v -> {
            this.config.quickSwapSlot = v;
        }));
        this.add(PvpSkillConfigScreen.label(col1, top + rowH * 2 + 4, w * 2 + 10, "Keybinds: configure under Options \u2192 Controls \u2192 PvpSkill"));
    }

    private void add(ClickableWidget w) {
        this.dynamicWidgets.add(w);
        this.addDrawableChild(w);
    }

    private void addPxSlider(int x, int y, int w, String label, Supplier<Float> get, Consumer<Float> set) {
        this.add(new RangeSlider(x, y, w, 20, label, -16.0f, 16.0f, 0.25f, get, v -> {
            set.accept((Float)v);
            PvpSkillClient.onConfigChanged();
        }, "%+.2f"));
    }

    private void addScaleSlider(int x, int y, int w, String label, Supplier<Float> get, Consumer<Float> set) {
        this.add(new RangeSlider(x, y, w, 20, label, 0.1f, 4.0f, 0.05f, get, v -> {
            set.accept((Float)v);
            PvpSkillClient.onConfigChanged();
        }, "%.2f"));
    }

    private void addRotSlider(int x, int y, int w, String label, Supplier<Float> get, Consumer<Float> set) {
        this.add(new RangeSlider(x, y, w, 20, label, -180.0f, 180.0f, 1.0f, get, v -> {
            set.accept((Float)v);
            PvpSkillClient.onConfigChanged();
        }, "%+.0f\u00b0"));
    }

    private CyclingButtonWidget<Boolean> toggleHud(int x, int y, int w, String label, PvpSkillConfig.HudPos pos) {
        return CyclingButtonWidget.onOffBuilder((boolean)pos.enabled).build(x, y, w, 20, Text.literal(label), (b, v) -> {
            pos.enabled = v;
            PvpSkillClient.onConfigChanged();
        });
    }

    private static ButtonWidget label(int x, int y, int w, String text) {
        ButtonWidget btn = ButtonWidget.builder(Text.literal(text).formatted(Formatting.GRAY), b -> {}).dimensions(x, y, w, 14).build();
        btn.active = false;
        return btn;
    }

    @Environment(EnvType.CLIENT)
    private static enum Category {
        TIER("Tier list"),
        HELD("Held item"),
        HUD("HUD"),
        RENDER("Render"),
        INPUT("Input");

        final String label;

        private Category(String l) {
            this.label = l;
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class ChunkSlider
    extends SliderWidget {
        private final PvpSkillConfig config;

        ChunkSlider(int x, int y, int width, int height, PvpSkillConfig config) {
            super(x, y, width, height, Text.empty(), (double)config.entityRenderDistanceChunks / 256.0);
            this.config = config;
            this.updateMessage();
        }

        protected void updateMessage() {
            int chunks = (int)Math.round(this.value * 256.0);
            this.setMessage(Text.literal(("Entity render distance: " + (chunks == 0 ? "vanilla" : chunks + " chunks"))));
        }

        protected void applyValue() {
            int chunks;
            this.config.entityRenderDistanceChunks = chunks = (int)Math.round(this.value * 256.0);
            PvpSkillClient.onConfigChanged();
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class RangeSlider
    extends SliderWidget {
        private final String label;
        private final float min;
        private final float max;
        private final float step;
        private final Supplier<Float> get;
        private final Consumer<Float> set;
        private final String fmt;

        RangeSlider(int x, int y, int w, int h, String label, float min, float max, float step, Supplier<Float> get, Consumer<Float> set, String fmt) {
            super(x, y, w, h, Text.empty(), (double)Math.max(0.0f, Math.min(1.0f, (get.get().floatValue() - min) / (max - min))));
            this.label = label;
            this.min = min;
            this.max = max;
            this.step = step;
            this.get = get;
            this.set = set;
            this.fmt = fmt;
            this.updateMessage();
        }

        private float current() {
            float raw = (float)((double)this.min + this.value * (double)(this.max - this.min));
            return (float)Math.round(raw / this.step) * this.step;
        }

        protected void updateMessage() {
            this.setMessage(Text.literal((this.label + ": " + String.format(this.fmt, Float.valueOf(this.current())))));
        }

        protected void applyValue() {
            this.set.accept(Float.valueOf(this.current()));
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class IntSlider
    extends SliderWidget {
        private final String label;
        private final int min;
        private final int max;
        private final Supplier<Integer> get;
        private final Consumer<Integer> set;

        IntSlider(int x, int y, int w, int h, String label, int min, int max, Supplier<Integer> get, Consumer<Integer> set) {
            super(x, y, w, h, Text.empty(), (double)(get.get() - min) / (double)(max - min));
            this.label = label;
            this.min = min;
            this.max = max;
            this.get = get;
            this.set = set;
            this.updateMessage();
        }

        private int current() {
            return (int)Math.round((double)this.min + this.value * (double)(this.max - this.min));
        }

        protected void updateMessage() {
            this.setMessage(Text.literal((this.label + ": " + this.current())));
        }

        protected void applyValue() {
            this.set.accept(this.current());
            PvpSkillClient.onConfigChanged();
        }
    }
}

