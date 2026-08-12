package com.bogdan.playtime.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.bogdan.playtime.PlaytimeClient;
import com.bogdan.playtime.config.PlaytimeConfig;
import com.bogdan.playtime.tracking.PlaytimeStats;
import com.bogdan.playtime.tracking.PlaytimeTracker;
import com.bogdan.playtime.tracking.WorldStats;
import com.bogdan.playtime.util.TimeFormatter;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The stats screen: overall totals on the left, per-world breakdown on the right. */
public class PlaytimeScreen extends Screen {
	private static final int LABEL_COLOR = 0xFFA0A0A0;
	private static final int VALUE_COLOR = 0xFFFFFFFF;
	private static final int HEADING_COLOR = 0xFFFFDD55;
	private static final int ROW_HEIGHT = 12;

	private final Screen parent;

	public PlaytimeScreen(Screen parent) {
		super(Component.translatable("playtime.screen.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int y = height - 28;

		addRenderableWidget(Button.builder(
				Component.translatable("playtime.button.settings"),
				b -> minecraft.gui.setScreen(new PlaytimeSettingsScreen(this)))
				.bounds(width / 2 - 154, y, 150, 20)
				.build());

		addRenderableWidget(Button.builder(
				Component.translatable("gui.done"),
				b -> onClose())
				.bounds(width / 2 + 4, y, 150, 20)
				.build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);

		PlaytimeTracker tracker = PlaytimeClient.tracker();
		PlaytimeConfig config = PlaytimeClient.config();

		if (tracker == null || config == null) {
			return;
		}

		graphics.centeredText(font, title, width / 2, 12, VALUE_COLOR);
		graphics.centeredText(font,
				Component.translatable("playtime.screen.currently", tracker.currentActivity().label()),
				width / 2, 24, LABEL_COLOR);

		int gap = 8;
		int columnWidth = Math.min(160, (width - gap * 3) / 2);
		int leftX = width / 2 - columnWidth - gap / 2;
		int rightX = width / 2 + gap / 2;
		int top = 44;
		int bottom = height - 36;

		drawOverall(graphics, tracker, config, leftX, columnWidth, top, bottom);
		drawWorlds(graphics, tracker, config, rightX, columnWidth, top, bottom);
	}

	private void drawOverall(GuiGraphicsExtractor graphics, PlaytimeTracker tracker,
			PlaytimeConfig config, int x, int columnWidth, int top, int bottom) {
		PlaytimeStats stats = tracker.stats();
		graphics.text(font, Component.translatable("playtime.screen.overall"), x, top, HEADING_COLOR);

		int y = top + ROW_HEIGHT + 2;

		y = row(graphics, x, columnWidth, y, bottom, "playtime.stat.session", format(tracker.sessionMillis(), config));
		y = row(graphics, x, columnWidth, y, bottom, "playtime.stat.today", format(stats.todayMillis, config));
		y = row(graphics, x, columnWidth, y, bottom, "playtime.stat.total", format(stats.total(), config));
		y = row(graphics, x, columnWidth, y, bottom, "playtime.stat.active", format(stats.activeMillis, config));
		y = row(graphics, x, columnWidth, y, bottom, "playtime.stat.afk", format(stats.afkMillis, config));
		y = row(graphics, x, columnWidth, y, bottom, "playtime.stat.menu", format(stats.menuMillis, config));
		y = row(graphics, x, columnWidth, y, bottom, "playtime.stat.title", format(stats.titleMillis, config));
		y = row(graphics, x, columnWidth, y, bottom, "playtime.stat.longest", format(stats.longestSessionMillis, config));
		y = row(graphics, x, columnWidth, y, bottom, "playtime.stat.sessions", String.valueOf(stats.sessions));
		y = row(graphics, x, columnWidth, y, bottom, "playtime.stat.first", TimeFormatter.date(stats.firstPlayed));
		row(graphics, x, columnWidth, y, bottom, "playtime.stat.last", TimeFormatter.date(stats.lastPlayed));
	}

	private void drawWorlds(GuiGraphicsExtractor graphics, PlaytimeTracker tracker,
			PlaytimeConfig config, int x, int columnWidth, int top, int bottom) {
		graphics.text(font, Component.translatable("playtime.screen.worlds"), x, top, HEADING_COLOR);

		int y = top + ROW_HEIGHT + 2;
		PlaytimeStats stats = tracker.stats();

		if (!config.trackPerWorld) {
			graphics.text(font, Component.translatable("playtime.screen.worlds_off"), x, y, LABEL_COLOR);
			return;
		}

		List<WorldStats> worlds = new ArrayList<>(stats.worlds.values());
		worlds.sort(Comparator.comparingLong(WorldStats::total).reversed());

		if (worlds.isEmpty()) {
			graphics.text(font, Component.translatable("playtime.screen.worlds_empty"), x, y, LABEL_COLOR);
			return;
		}

		// Leave a row spare so the "and N more" note always has somewhere to go.
		int maxRows = Math.max(1, (bottom - y) / ROW_HEIGHT - 1);
		int shown = Math.min(maxRows, worlds.size());
		WorldStats current = tracker.currentWorld();

		for (int i = 0; i < shown; i++) {
			WorldStats world = worlds.get(i);
			String name = world.name == null || world.name.isBlank() ? "?" : world.name;
			int color = world == current ? HEADING_COLOR : VALUE_COLOR;
			y = row(graphics, x, columnWidth, y, bottom, name, format(world.total(), config), LABEL_COLOR, color);
		}

		int remaining = worlds.size() - shown;

		if (remaining > 0) {
			graphics.text(font, Component.translatable("playtime.screen.worlds_more", remaining), x, y, LABEL_COLOR);
		}
	}

	private String format(long millis, PlaytimeConfig config) {
		return TimeFormatter.format(millis, config.timeFormat);
	}

	private int row(GuiGraphicsExtractor graphics, int x, int columnWidth, int y, int bottom,
			String labelKey, String value) {
		return row(graphics, x, columnWidth, y, bottom,
				Component.translatable(labelKey).getString(), value, LABEL_COLOR, VALUE_COLOR);
	}

	/**
	 * Draws one label/value line, value right-aligned. Returns the next y, and
	 * draws nothing once the rows would run into the buttons.
	 */
	private int row(GuiGraphicsExtractor graphics, int x, int columnWidth, int y, int bottom,
			String label, String value, int labelColor, int valueColor) {
		if (y + ROW_HEIGHT > bottom) {
			return y;
		}

		int valueWidth = font.width(value);
		graphics.text(font, value, x + columnWidth - valueWidth, y, valueColor);

		int room = columnWidth - valueWidth - 6;
		String shown = font.width(label) > room ? font.plainSubstrByWidth(label, room) : label;
		graphics.text(font, shown, x, y, labelColor);

		return y + ROW_HEIGHT;
	}

	@Override
	public void onClose() {
		PlaytimeClient.tracker().save();
		minecraft.gui.setScreen(parent);
	}
}
