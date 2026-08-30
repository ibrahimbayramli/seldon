package io.github.ibrahimbayramli.seldon.job;

final class DurationFormats {

	private DurationFormats() {
	}

	static String format(Long millis) {
		if (millis == null) {
			return null;
		}
		long value = Math.max(0, millis);
		if (value < 1000) {
			return value + "ms";
		}
		if (value < 60_000) {
			return stripZero(value / 1000.0) + "s";
		}
		long minutes = value / 60_000;
		long seconds = (value % 60_000) / 1000;
		if (minutes < 60) {
			return seconds == 0 ? minutes + "m" : minutes + "m " + seconds + "s";
		}
		long hours = minutes / 60;
		long remainMinutes = minutes % 60;
		return remainMinutes == 0 ? hours + "h" : hours + "h " + remainMinutes + "m";
	}

	private static String stripZero(double seconds) {
		String formatted = String.format(java.util.Locale.ROOT, "%.1f", seconds);
		if (formatted.endsWith(".0")) {
			return formatted.substring(0, formatted.length() - 2);
		}
		return formatted;
	}

}
