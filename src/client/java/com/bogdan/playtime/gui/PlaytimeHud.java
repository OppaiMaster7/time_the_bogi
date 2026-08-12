package com.bogdan.playtime.gui;

import java.util.ArrayList;
import java.util.List;

import com.bogdan.playtime.PlaytimeClient;
import com.bogdan.playtime.config.HudCorner;
import com.bogdan.playtime.config.PlaytimeConfig;
import com.bogdan.playtime.tracking.PlaytimeStats;
import com.bogdan.playtime.tracking.PlaytimeTracker;
import com.bogdan.playtime.tracking.WorldStats;
import com.bogdan.playtime.util.TimeFormatter;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The corner overlay. Vanilla skips the whole HUD stack while the GUI is hidden
 * or a screen is open, so this only has to worry about its own toggle.
 */
public class PlaytimeHud implements HudElement {
	private static final int PADDING = 3;

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		PlaytimeConfig config = PlaytimeClient.config();
		PlaytimeTracker tracker = PlaytimeClient.tracker();

		if (config == null || tracker == null || !config.hudEnabled) {
			return;
		}

		List<String> lines = buildLines(config, tracker);

		if (lines.isEmpty()) {
			return;
		}

		Minecraft client = Minecraft.getInstance();
		Font font = client.font;

		int lineHeight = font.lineHeight + 1;
		int widest = 0;

		for (String line : lines) {
			widest = Math.max(widest, font.width(line));
		}

		int boxWidth = widest + PADDING * 2;
		int boxHeight = lines.size() * lineHeight - 1 + PADDING * 2;

		float scale = config.hudScalePercent / 100.0F;
		// Work in post-scale coordinates so the corner anchoring stays correct.
		int screenWidth = (int) (graphics.guiWidth() / scale);
		int screenHeight = (int) (graphics.guiHeight() / scale);

		HudCorner corner = config.hudCorner;
		int x = corner.right ? screenWidth - boxWidth - config.hudOffsetX : config.hudOffsetX;
		int y = corner.bottom ? screenHeight - boxHeight - config.hudOffsetY : config.hudOffsetY;

		graphics.pose().pushMatrix();
		graphics.pose().scale(scale, scale);

		if (config.hudBackground && config.hudBackgroundOpacity > 0) {
			graphics.fill(x, y, x + boxWidth, y + boxHeight, config.hudBackgroundOpacity << 24);
		}

		int color = 0xFF000000 | config.hudTextColor;

		for (int i = 0; i < lines.size(); i++) {
			graphics.text(font, lines.get(i), x + PADDING, y + PADDING + i * lineHeight, color);
		}

		graphics.pose().popMatrix();
	}

	private static List<String> buildLines(PlaytimeConfig config, PlaytimeTracker tracker) {
		PlaytimeStats stats = tracker.stats();
		List<String> lines = new ArrayList<>();

		if (config.hudShowSession) {
			add(lines, config, "Session", tracker.sessionMillis());
		}

		if (config.hudShowToday) {
			add(lines, config, "Today", stats.todayMillis);
		}

		if (config.hudShowTotal) {
			add(lines, config, "Total", stats.total());
		}

		if (config.hudShowWorld) {
			WorldStats world = tracker.currentWorld();
			add(lines, config, "World", world == null ? 0L : world.total());
		}

		if (config.hudShowActive) {
			add(lines, config, "Active", stats.activeMillis);
		}

		if (config.hudShowAfk) {
			add(lines, config, "AFK", stats.afkMillis);
		}

		if (config.hudShowMenu) {
			add(lines, config, "Menus", stats.menuMillis);
		}

		return lines;
	}

	private static void add(List<String> lines, PlaytimeConfig config, String label, long millis) {
		String value = TimeFormatter.format(millis, config.timeFormat);
		lines.add(config.hudShowLabels ? label + ": " + value : value);
	}
}
