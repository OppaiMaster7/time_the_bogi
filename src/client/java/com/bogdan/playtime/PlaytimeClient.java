package com.bogdan.playtime;

import java.nio.file.Path;

import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.bogdan.playtime.config.PlaytimeConfig;
import com.bogdan.playtime.gui.MenuButtons;
import com.bogdan.playtime.gui.PlaytimeHud;
import com.bogdan.playtime.gui.PlaytimeScreen;
import com.bogdan.playtime.storage.JsonStore;
import com.bogdan.playtime.tracking.PlaytimeStats;
import com.bogdan.playtime.tracking.PlaytimeTracker;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class PlaytimeClient implements ClientModInitializer {
	public static final String MOD_ID = "playtime";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static PlaytimeConfig config;
	private static PlaytimeTracker tracker;
	private static Path configPath;

	private static KeyMapping toggleHudKey;
	private static KeyMapping openScreenKey;

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static PlaytimeConfig config() {
		return config;
	}

	public static PlaytimeTracker tracker() {
		return tracker;
	}

	public static void saveConfig() {
		JsonStore.save(configPath, config);
	}

	@Override
	public void onInitializeClient() {
		Path dir = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);
		configPath = dir.resolve("config.json");
		Path statsPath = dir.resolve("stats.json");

		config = JsonStore.load(configPath, PlaytimeConfig.class, PlaytimeConfig::new);
		config.sanitise();

		PlaytimeStats stats = JsonStore.load(statsPath, PlaytimeStats.class, PlaytimeStats::new);
		stats.sanitise();

		tracker = new PlaytimeTracker(stats, config, statsPath);

		toggleHudKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.playtime.toggle_hud", GLFW.GLFW_KEY_F6, KeyMapping.Category.MISC));
		openScreenKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.playtime.open_screen", GLFW.GLFW_KEY_UNKNOWN, KeyMapping.Category.MISC));

		ClientLifecycleEvents.CLIENT_STARTED.register(client -> tracker.beginSession());

		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
			tracker.save();
			saveConfig();
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			tracker.tick(client);

			while (toggleHudKey.consumeClick()) {
				config.hudEnabled = !config.hudEnabled;
				saveConfig();
			}

			while (openScreenKey.consumeClick()) {
				client.gui.setScreen(new PlaytimeScreen(client.gui.screen()));
			}
		});

		HudElementRegistry.addLast(id("overlay"), new PlaytimeHud());
		MenuButtons.register();

		LOGGER.info("Playtime Tracker ready");
	}
}
