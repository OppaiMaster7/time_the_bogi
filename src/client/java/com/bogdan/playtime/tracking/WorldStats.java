package com.bogdan.playtime.tracking;

/** Accumulated time for one save file or one server. */
public class WorldStats {
	/** Human-readable name shown in the UI (save name, or server name/address). */
	public String name = "";
	public boolean multiplayer;

	public long activeMillis;
	public long afkMillis;
	public long menuMillis;

	public long sessions;
	public long lastPlayed;

	public long total() {
		return activeMillis + afkMillis + menuMillis;
	}
}
