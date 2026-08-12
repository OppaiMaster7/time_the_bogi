package com.bogdan.playtime.tracking;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The persisted numbers. Everything is milliseconds of wall-clock time, split
 * into four buckets that never overlap, so they always sum to {@link #total()}.
 */
public class PlaytimeStats {
	/** Bumped if the on-disk shape ever changes, so old files can be migrated. */
	public int version = 1;

	/** In a world, playing. */
	public long activeMillis;
	/** In a world, but no input for longer than the AFK threshold. */
	public long afkMillis;
	/** In a world with a screen open (inventory, pause, chest...). */
	public long menuMillis;
	/** Not in a world at all — title screen, world list, options. */
	public long titleMillis;

	public long sessions;
	public long longestSessionMillis;
	public long firstPlayed;
	public long lastPlayed;

	/** Time played on {@link #todayEpochDay}; resets when the local date rolls over. */
	public long todayMillis;
	public long todayEpochDay = -1L;

	public Map<String, WorldStats> worlds = new LinkedHashMap<>();

	/** Every tracked millisecond, including time spent outside a world. */
	public long total() {
		return activeMillis + afkMillis + menuMillis + titleMillis;
	}

	/** Time with a world actually loaded. */
	public long inWorld() {
		return activeMillis + afkMillis + menuMillis;
	}

	/** Gson can leave collections null if the file was hand-edited. */
	public void sanitise() {
		if (worlds == null) {
			worlds = new LinkedHashMap<>();
		}

		worlds.values().removeIf(java.util.Objects::isNull);
	}
}
