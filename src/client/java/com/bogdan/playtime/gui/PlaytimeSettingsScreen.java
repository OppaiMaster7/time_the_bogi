package com.bogdan.playtime.gui;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import com.bogdan.playtime.PlaytimeClient;
import com.bogdan.playtime.config.HudCorner;
import com.bogdan.playtime.config.PlaytimeConfig;
import com.bogdan.playtime.config.TimeFormat;
import com.bogdan.playtime.util.TimeFormatter;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Settings, split across three pages so every option fits without needing a
 * scrolling list.
 */
public class PlaytimeSettingsScreen extends Screen {
	private static final int PAGES = 3;
	private static final int SLOTS_PER_COLUMN = 6;
	private static final int BUTTON_WIDTH = 150;
	private static final int BUTTON_HEIGHT = 20;

	private static final List<Integer> SCALES = List.of(50, 75, 100, 125, 150, 175, 200);
	private static final List<Integer> OPACITIES = List.of(0, 32, 64, 96, 128, 160, 192, 224, 255);
	private static final List<Integer> OFFSETS = List.of(0, 2, 4, 8, 16, 32);
	private static final List<Integer> AFK_SECONDS = List.of(30, 60, 120, 300, 600, 900, 1800);
	private static final List<Integer> AUTOSAVE_SECONDS = List.of(5, 15, 30, 60, 120, 300);

	private final Screen parent;
	private int page;

	public PlaytimeSettingsScreen(Screen parent) {
		super(Component.translatable("playtime.settings.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		PlaytimeConfig config = PlaytimeClient.config();

		switch (page) {
			case 0 -> displayPage(config);
			case 1 -> contentsPage(config);
			default -> trackingPage(config);
		}

		int navY = height - 52;

		addRenderableWidget(Button.builder(Component.literal("<"), b -> flipPage(-1))
				.bounds(width / 2 - 154, navY, 20, 20).build());
		addRenderableWidget(Button.builder(Component.literal(">"), b -> flipPage(1))
				.bounds(width / 2 + 134, navY, 20, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
				.bounds(width / 2 - 75, height - 28, BUTTON_WIDTH, BUTTON_HEIGHT).build());
	}

	private void flipPage(int direction) {
		page = Math.floorMod(page + direction, PAGES);
		rebuildWidgets();
	}

	// ----------------------------------------------------------------- pages

	private void displayPage(PlaytimeConfig config) {
		option(0, "playtime.option.time_format", config.timeFormat,
				List.of(TimeFormat.values()), TimeFormat::label, v -> config.timeFormat = v);
		toggle(1, "playtime.option.hud_enabled", config.hudEnabled, v -> config.hudEnabled = v);
		option(2, "playtime.option.hud_corner", config.hudCorner,
				List.of(HudCorner.values()), HudCorner::label, v -> config.hudCorner = v);
		number(3, "playtime.option.hud_scale", config.hudScalePercent, SCALES,
				v -> Component.literal(v + "%"), v -> config.hudScalePercent = v);
		toggle(4, "playtime.option.hud_background", config.hudBackground, v -> config.hudBackground = v);
		number(5, "playtime.option.hud_opacity", config.hudBackgroundOpacity, OPACITIES,
				v -> Component.literal(String.valueOf(v)), v -> config.hudBackgroundOpacity = v);
		toggle(6, "playtime.option.hud_labels", config.hudShowLabels, v -> config.hudShowLabels = v);
		number(7, "playtime.option.hud_offset_x", config.hudOffsetX, OFFSETS,
				v -> Component.literal(v + "px"), v -> config.hudOffsetX = v);
		number(8, "playtime.option.hud_offset_y", config.hudOffsetY, OFFSETS,
				v -> Component.literal(v + "px"), v -> config.hudOffsetY = v);
	}

	private void contentsPage(PlaytimeConfig config) {
		toggle(0, "playtime.option.show_session", config.hudShowSession, v -> config.hudShowSession = v);
		toggle(1, "playtime.option.show_today", config.hudShowToday, v -> config.hudShowToday = v);
		toggle(2, "playtime.option.show_total", config.hudShowTotal, v -> config.hudShowTotal = v);
		toggle(3, "playtime.option.show_world", config.hudShowWorld, v -> config.hudShowWorld = v);
		toggle(4, "playtime.option.show_active", config.hudShowActive, v -> config.hudShowActive = v);
		toggle(5, "playtime.option.show_afk", config.hudShowAfk, v -> config.hudShowAfk = v);
		toggle(6, "playtime.option.show_menu", config.hudShowMenu, v -> config.hudShowMenu = v);
	}

	private void trackingPage(PlaytimeConfig config) {
		number(0, "playtime.option.afk_threshold", config.afkThresholdSeconds, AFK_SECONDS,
				v -> Component.literal(TimeFormatter.format(v * 1000L, TimeFormat.COMPACT)),
				v -> config.afkThresholdSeconds = v);
		toggle(1, "playtime.option.idle_menu_afk", config.countIdleInMenuAsAfk,
				v -> config.countIdleInMenuAsAfk = v);
		toggle(2, "playtime.option.track_per_world", config.trackPerWorld, v -> config.trackPerWorld = v);
		number(3, "playtime.option.autosave", config.autosaveSeconds, AUTOSAVE_SECONDS,
				v -> Component.literal(TimeFormatter.format(v * 1000L, TimeFormat.COMPACT)),
				v -> config.autosaveSeconds = v);
		toggle(4, "playtime.option.button_title", config.buttonOnTitleScreen,
				v -> config.buttonOnTitleScreen = v);
		toggle(5, "playtime.option.button_pause", config.buttonOnPauseScreen,
				v -> config.buttonOnPauseScreen = v);
		toggle(6, "playtime.option.button_options", config.buttonInOptions, v -> config.buttonInOptions = v);
	}

	// --------------------------------------------------------------- widgets

	private int slotX(int slot) {
		return slot < SLOTS_PER_COLUMN ? width / 2 - 155 : width / 2 + 5;
	}

	private int slotY(int slot) {
		return 44 + (slot % SLOTS_PER_COLUMN) * 24;
	}

	private <T> void option(int slot, String key, T current, List<T> values,
			Function<T, Component> naming, Consumer<T> setter) {
		addRenderableWidget(CycleButton.builder(naming, current)
				.withValues(values)
				.create(slotX(slot), slotY(slot), BUTTON_WIDTH, BUTTON_HEIGHT,
						Component.translatable(key),
						(button, value) -> {
							setter.accept(value);
							PlaytimeClient.saveConfig();
						}));
	}

	private void toggle(int slot, String key, boolean current, Consumer<Boolean> setter) {
		addRenderableWidget(CycleButton.onOffBuilder(current)
				.create(slotX(slot), slotY(slot), BUTTON_WIDTH, BUTTON_HEIGHT,
						Component.translatable(key),
						(button, value) -> {
							setter.accept(value);
							PlaytimeClient.saveConfig();
						}));
	}

	private void number(int slot, String key, int current, List<Integer> values,
			Function<Integer, Component> naming, Consumer<Integer> setter) {
		option(slot, key, nearest(values, current), values, naming, setter);
	}

	/** A hand-edited config can hold a value that isn't on the cycle list. */
	private static Integer nearest(List<Integer> values, int current) {
		Integer best = values.get(0);

		for (Integer value : values) {
			if (Math.abs(value - current) < Math.abs(best - current)) {
				best = value;
			}
		}

		return best;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);

		graphics.centeredText(font, title, width / 2, 14, 0xFFFFFFFF);
		graphics.centeredText(font,
				Component.translatable("playtime.settings.page", page + 1, PAGES),
				width / 2, height - 46, 0xFFA0A0A0);
	}

	@Override
	public void onClose() {
		PlaytimeClient.config().sanitise();
		PlaytimeClient.saveConfig();
		minecraft.gui.setScreen(parent);
	}
}
