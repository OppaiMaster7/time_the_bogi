package com.bogdan.playtime.config;

/**
 * Everything the user can tweak. Plain public fields so Gson can round-trip it
 * without any adapters; the defaults here are what a fresh install gets.
 */
public class PlaytimeConfig {
	// ---- display ----
	public TimeFormat timeFormat = TimeFormat.COMPACT;

	// ---- HUD overlay ----
	public boolean hudEnabled = true;
	public HudCorner hudCorner = HudCorner.TOP_LEFT;
	public int hudOffsetX = 4;
	public int hudOffsetY = 4;
	/** Percent, so it survives JSON round-tripping without float noise. */
	public int hudScalePercent = 100;
	public boolean hudBackground = true;
	public int hudBackgroundOpacity = 128;
	public boolean hudShowLabels = true;
	public int hudTextColor = 0xFFFFFF;

	// ---- which rows the HUD shows ----
	public boolean hudShowSession = true;
	public boolean hudShowToday = false;
	public boolean hudShowTotal = true;
	public boolean hudShowWorld = false;
	public boolean hudShowActive = false;
	public boolean hudShowAfk = false;
	public boolean hudShowMenu = false;

	// ---- tracking behaviour ----
	public int afkThresholdSeconds = 300;
	/** When true, idling with a menu open counts as AFK rather than menu time. */
	public boolean countIdleInMenuAsAfk = false;
	public boolean trackPerWorld = true;
	public int autosaveSeconds = 30;

	// ---- where the "Playtime" button appears ----
	public boolean buttonOnTitleScreen = true;
	public boolean buttonOnPauseScreen = true;
	public boolean buttonInOptions = true;

	/** Clamps anything a hand-edited config file might have gotten wrong. */
	public void sanitise() {
		if (timeFormat == null) {
			timeFormat = TimeFormat.COMPACT;
		}

		if (hudCorner == null) {
			hudCorner = HudCorner.TOP_LEFT;
		}

		hudOffsetX = clamp(hudOffsetX, 0, 200);
		hudOffsetY = clamp(hudOffsetY, 0, 200);
		hudScalePercent = clamp(hudScalePercent, 50, 200);
		hudBackgroundOpacity = clamp(hudBackgroundOpacity, 0, 255);
		hudTextColor = clamp(hudTextColor, 0, 0xFFFFFF);
		afkThresholdSeconds = clamp(afkThresholdSeconds, 10, 3600);
		autosaveSeconds = clamp(autosaveSeconds, 5, 600);
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}
}
