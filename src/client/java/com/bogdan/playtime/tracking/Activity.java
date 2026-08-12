package com.bogdan.playtime.tracking;

import net.minecraft.network.chat.Component;

/** What the player was doing during a given tick. Exactly one applies at a time. */
public enum Activity {
	ACTIVE("active"),
	AFK("afk"),
	MENU_INGAME("menu"),
	MENU_TITLE("title");

	private final String key;

	Activity(String key) {
		this.key = key;
	}

	public Component label() {
		return Component.translatable("playtime.activity." + key);
	}
}
