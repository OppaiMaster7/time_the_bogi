package com.bogdan.playtime.tracking;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Objects;

import com.bogdan.playtime.config.PlaytimeConfig;
import com.bogdan.playtime.storage.JsonStore;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;

/**
 * Drives the counters. Ticked once per client tick and measures wall-clock time
 * rather than counting ticks, so lag and a throttled background window don't
 * skew the numbers.
 */
public final class PlaytimeTracker {
	/**
	 * A single tick should never account for more than this. Sleep/hibernate
	 * produces gaps of minutes or hours that are plainly not playtime; a genuine
	 * lag spike is seconds, so it still gets counted (up to this cap).
	 */
	private static final long MAX_TICK_DELTA_MS = 10_000L;

	private final PlaytimeStats stats;
	private final PlaytimeConfig config;
	private final Path statsPath;

	private long lastTickMs = -1L;
	private long lastSaveMs;
	private long lastInputMs;

	private double lastMouseX = Double.NaN;
	private double lastMouseY = Double.NaN;
	private float lastYaw;
	private float lastPitch;

	private long sessionActive;
	private long sessionAfk;
	private long sessionMenu;
	private long sessionTitle;

	private String currentWorldKey;
	private String currentWorldName = "";
	private boolean currentWorldMultiplayer;
	private Activity currentActivity = Activity.MENU_TITLE;

	public PlaytimeTracker(PlaytimeStats stats, PlaytimeConfig config, Path statsPath) {
		this.stats = stats;
		this.config = config;
		this.statsPath = statsPath;
	}

	/** Called once when the game finishes starting. */
	public void beginSession() {
		long now = System.currentTimeMillis();
		stats.sessions++;

		if (stats.firstPlayed <= 0L) {
			stats.firstPlayed = now;
		}

		lastInputMs = now;
		lastTickMs = -1L;
		lastSaveMs = now;
	}

	public void tick(Minecraft client) {
		long now = System.currentTimeMillis();

		// First tick only establishes a baseline — there is no interval yet.
		if (lastTickMs < 0L) {
			lastTickMs = now;
			lastInputMs = now;
			return;
		}

		long delta = now - lastTickMs;
		lastTickMs = now;

		if (delta <= 0L) {
			return;
		}

		delta = Math.min(delta, MAX_TICK_DELTA_MS);

		pollInput(client, now);
		updateCurrentWorld(client);

		currentActivity = classify(client, now);
		record(currentActivity, delta);

		if (now - lastSaveMs >= config.autosaveSeconds * 1000L) {
			save();
			lastSaveMs = now;
		}
	}

	// ---------------------------------------------------------------- input

	/**
	 * Refreshes {@link #lastInputMs} if the player did anything. Mouse position
	 * covers menus; yaw/pitch covers looking around in-game, where the cursor is
	 * locked and its raw position stops changing.
	 */
	private void pollInput(Minecraft client, long now) {
		boolean active = false;

		double mouseX = client.mouseHandler.xpos();
		double mouseY = client.mouseHandler.ypos();

		if (Double.isNaN(lastMouseX)) {
			lastMouseX = mouseX;
			lastMouseY = mouseY;
		} else if (mouseX != lastMouseX || mouseY != lastMouseY) {
			active = true;
			lastMouseX = mouseX;
			lastMouseY = mouseY;
		}

		if (client.mouseHandler.isLeftPressed()
				|| client.mouseHandler.isRightPressed()
				|| client.mouseHandler.isMiddlePressed()) {
			active = true;
		}

		LocalPlayer player = client.player;

		if (player != null) {
			if (player.getYRot() != lastYaw || player.getXRot() != lastPitch) {
				active = true;
			}

			lastYaw = player.getYRot();
			lastPitch = player.getXRot();
		}

		Options options = client.options;

		if (options != null && (options.keyUp.isDown() || options.keyDown.isDown()
				|| options.keyLeft.isDown() || options.keyRight.isDown()
				|| options.keyJump.isDown() || options.keyShift.isDown()
				|| options.keySprint.isDown() || options.keyAttack.isDown()
				|| options.keyUse.isDown())) {
			active = true;
		}

		if (active) {
			lastInputMs = now;
		}
	}

	private Activity classify(Minecraft client, long now) {
		if (client.level == null) {
			return Activity.MENU_TITLE;
		}

		boolean idle = now - lastInputMs >= config.afkThresholdSeconds * 1000L;

		if (client.gui.screen() != null) {
			return idle && config.countIdleInMenuAsAfk ? Activity.AFK : Activity.MENU_INGAME;
		}

		return idle ? Activity.AFK : Activity.ACTIVE;
	}

	// ------------------------------------------------------------ recording

	private void record(Activity activity, long delta) {
		switch (activity) {
			case ACTIVE -> {
				stats.activeMillis += delta;
				sessionActive += delta;
			}
			case AFK -> {
				stats.afkMillis += delta;
				sessionAfk += delta;
			}
			case MENU_INGAME -> {
				stats.menuMillis += delta;
				sessionMenu += delta;
			}
			case MENU_TITLE -> {
				stats.titleMillis += delta;
				sessionTitle += delta;
			}
		}

		stats.lastPlayed = System.currentTimeMillis();

		long today = LocalDate.now().toEpochDay();

		if (stats.todayEpochDay != today) {
			stats.todayEpochDay = today;
			stats.todayMillis = 0L;
		}

		stats.todayMillis += delta;

		long session = sessionMillis();

		if (session > stats.longestSessionMillis) {
			stats.longestSessionMillis = session;
		}

		if (config.trackPerWorld && activity != Activity.MENU_TITLE && currentWorldKey != null) {
			// Created lazily so switching per-world tracking on mid-session works.
			WorldStats world = worldEntry(currentWorldKey);

			switch (activity) {
				case ACTIVE -> world.activeMillis += delta;
				case AFK -> world.afkMillis += delta;
				case MENU_INGAME -> world.menuMillis += delta;
				default -> {
				}
			}

			world.lastPlayed = stats.lastPlayed;
		}
	}

	// --------------------------------------------------------------- worlds

	private void updateCurrentWorld(Minecraft client) {
		String key = worldKey(client);

		if (Objects.equals(key, currentWorldKey)) {
			return;
		}

		currentWorldKey = key;

		if (key != null) {
			currentWorldName = worldName(client);
			currentWorldMultiplayer = client.getSingleplayerServer() == null;

			if (config.trackPerWorld) {
				WorldStats world = worldEntry(key);
				world.sessions++;
				world.lastPlayed = System.currentTimeMillis();
			}
		}

		// Entering or leaving a world is a natural save point.
		save();
	}

	private WorldStats worldEntry(String key) {
		WorldStats world = stats.worlds.computeIfAbsent(key, k -> new WorldStats());
		world.name = currentWorldName;
		world.multiplayer = currentWorldMultiplayer;
		return world;
	}

	private static String worldKey(Minecraft client) {
		if (client.level == null) {
			return null;
		}

		IntegratedServer singleplayer = client.getSingleplayerServer();

		if (singleplayer != null) {
			return "sp:" + singleplayer.getWorldData().getLevelName();
		}

		ServerData server = client.getCurrentServer();
		return server != null ? "mp:" + server.ip : "mp:unknown";
	}

	private static String worldName(Minecraft client) {
		IntegratedServer singleplayer = client.getSingleplayerServer();

		if (singleplayer != null) {
			return singleplayer.getWorldData().getLevelName();
		}

		ServerData server = client.getCurrentServer();

		if (server == null) {
			return "Unknown server";
		}

		return server.name != null && !server.name.isBlank() ? server.name : server.ip;
	}

	// -------------------------------------------------------------- queries

	public PlaytimeStats stats() {
		return stats;
	}

	public Activity currentActivity() {
		return currentActivity;
	}

	public long sessionMillis() {
		return sessionActive + sessionAfk + sessionMenu + sessionTitle;
	}

	public long sessionActive() {
		return sessionActive;
	}

	public long sessionAfk() {
		return sessionAfk;
	}

	public long sessionMenu() {
		return sessionMenu;
	}

	public long sessionTitle() {
		return sessionTitle;
	}

	/** Stats for the world the player is currently in, or {@code null} if none. */
	public WorldStats currentWorld() {
		return currentWorldKey == null ? null : stats.worlds.get(currentWorldKey);
	}

	/** Milliseconds since the last detected input. */
	public long idleMillis() {
		return Math.max(0L, System.currentTimeMillis() - lastInputMs);
	}

	public void save() {
		JsonStore.save(statsPath, stats);
	}
}
