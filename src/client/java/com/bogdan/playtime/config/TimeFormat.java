package com.bogdan.playtime.config;

import net.minecraft.network.chat.Component;

/**
 * How a duration is written out. Purely a display choice — the underlying
 * numbers are always stored as milliseconds.
 */
public enum TimeFormat {
	/** {@code 3d 4h 12m} — largest units first, zeroes dropped. */
	COMPACT("compact"),
	/** {@code 3d 4h 12m 33s} — same as compact but keeps seconds. */
	FULL("full"),
	/** {@code 3 days, 4 hours, 12 minutes} */
	VERBOSE("verbose"),
	/** {@code 76:12:33} — hours never roll over into days. */
	CLOCK("clock"),
	/** {@code 76h 12m} */
	HOURS_MINUTES("hours_minutes"),
	/** {@code 76.2h} */
	HOURS("hours"),
	/** {@code 4,572 min} */
	MINUTES("minutes"),
	/** {@code 274,320 s} */
	SECONDS("seconds");

	private final String key;

	TimeFormat(String key) {
		this.key = key;
	}

	public Component label() {
		return Component.translatable("playtime.format." + key);
	}
}
