package com.bogdan.playtime.config;

import net.minecraft.network.chat.Component;

/** Which corner of the screen the HUD overlay anchors to. */
public enum HudCorner {
	TOP_LEFT("top_left", false, false),
	TOP_RIGHT("top_right", true, false),
	BOTTOM_LEFT("bottom_left", false, true),
	BOTTOM_RIGHT("bottom_right", true, true);

	private final String key;
	public final boolean right;
	public final boolean bottom;

	HudCorner(String key, boolean right, boolean bottom) {
		this.key = key;
		this.right = right;
		this.bottom = bottom;
	}

	public Component label() {
		return Component.translatable("playtime.corner." + key);
	}
}
