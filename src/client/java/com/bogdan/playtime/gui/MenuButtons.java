package com.bogdan.playtime.gui;

import com.bogdan.playtime.PlaytimeClient;
import com.bogdan.playtime.config.PlaytimeConfig;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;

/** Adds the "Playtime" button to the title screen, pause menu and options screen. */
public final class MenuButtons {
	private MenuButtons() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			PlaytimeConfig config = PlaytimeClient.config();

			if (config == null || !wantsButton(config, screen)) {
				return;
			}

			Button button = Button.builder(
					Component.translatable("playtime.button.open"),
					b -> client.gui.setScreen(new PlaytimeScreen(screen)))
					// Sits above the title screen's version string in the bottom-left.
					.bounds(4, scaledHeight - 34, 80, 20)
					.build();

			Screens.getWidgets(screen).add(button);
		});
	}

	private static boolean wantsButton(PlaytimeConfig config, net.minecraft.client.gui.screens.Screen screen) {
		if (screen instanceof TitleScreen) {
			return config.buttonOnTitleScreen;
		}

		if (screen instanceof PauseScreen) {
			return config.buttonOnPauseScreen;
		}

		if (screen instanceof OptionsScreen) {
			return config.buttonInOptions;
		}

		return false;
	}
}
