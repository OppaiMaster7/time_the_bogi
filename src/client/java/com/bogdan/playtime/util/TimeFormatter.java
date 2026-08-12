package com.bogdan.playtime.util;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import com.bogdan.playtime.config.TimeFormat;

/** Turns millisecond durations into human-readable strings. */
public final class TimeFormatter {
	private static final DateTimeFormatter DATE = DateTimeFormatter
			.ofPattern("d MMM yyyy, HH:mm")
			.withZone(ZoneId.systemDefault());

	private TimeFormatter() {
	}

	public static String format(long millis, TimeFormat style) {
		if (millis < 0) {
			millis = 0;
		}

		long totalSeconds = millis / 1000L;
		long days = totalSeconds / 86400L;
		long hours = (totalSeconds % 86400L) / 3600L;
		long minutes = (totalSeconds % 3600L) / 60L;
		long seconds = totalSeconds % 60L;
		long totalHours = totalSeconds / 3600L;

		return switch (style) {
			case COMPACT -> compact(days, hours, minutes, seconds, false);
			case FULL -> compact(days, hours, minutes, seconds, true);
			case VERBOSE -> verbose(days, hours, minutes, seconds);
			case CLOCK -> String.format("%d:%02d:%02d", totalHours, minutes, seconds);
			case HOURS_MINUTES -> String.format("%dh %02dm", totalHours, minutes);
			case HOURS -> String.format("%.1fh", totalSeconds / 3600.0);
			case MINUTES -> String.format("%,d min", totalSeconds / 60L);
			case SECONDS -> String.format("%,d s", totalSeconds);
		};
	}

	private static String compact(long days, long hours, long minutes, long seconds, boolean withSeconds) {
		StringBuilder sb = new StringBuilder();

		if (days > 0) {
			sb.append(days).append("d ");
		}

		if (days > 0 || hours > 0) {
			sb.append(hours).append("h ");
		}

		if (days > 0 || hours > 0 || minutes > 0) {
			sb.append(minutes).append("m ");
		}

		if (withSeconds || sb.isEmpty()) {
			sb.append(seconds).append("s");
		}

		return sb.toString().trim();
	}

	private static String verbose(long days, long hours, long minutes, long seconds) {
		StringBuilder sb = new StringBuilder();

		if (days > 0) {
			append(sb, days, "day");
		}

		if (hours > 0) {
			append(sb, hours, "hour");
		}

		if (minutes > 0) {
			append(sb, minutes, "minute");
		}

		if (sb.isEmpty()) {
			append(sb, seconds, "second");
		}

		return sb.toString();
	}

	private static void append(StringBuilder sb, long value, String unit) {
		if (!sb.isEmpty()) {
			sb.append(", ");
		}

		sb.append(value).append(' ').append(unit);

		if (value != 1L) {
			sb.append('s');
		}
	}

	/** Formats an epoch-millis timestamp as a local date, or {@code "never"} if unset. */
	public static String date(long epochMillis) {
		return epochMillis <= 0L ? "never" : DATE.format(Instant.ofEpochMilli(epochMillis));
	}
}
