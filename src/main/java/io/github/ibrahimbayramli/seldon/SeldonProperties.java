package io.github.ibrahimbayramli.seldon;

import java.util.Locale;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for the Seldon job panel.
 */
@ConfigurationProperties(prefix = "seldon")
public class SeldonProperties {

	/**
	 * Whether the panel is registered.
	 */
	private boolean enabled = true;

	/**
	 * Servlet path of the panel, without a trailing slash.
	 */
	private String path = "/seldon";

	/**
	 * How many completed runs to keep per job in process memory.
	 */
	private int historySize = 50;

	/**
	 * Host application name shown in the panel header. Defaults to {@code spring.application.name}.
	 */
	private String applicationName;

	public boolean isEnabled() {
		return this.enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public String getPath() {
		return this.path;
	}

	public void setPath(String path) {
		if (path == null || path.isBlank()) {
			this.path = "/seldon";
			return;
		}
		String normalized = path.startsWith("/") ? path : "/" + path;
		if (normalized.length() > 1 && normalized.endsWith("/")) {
			normalized = normalized.substring(0, normalized.length() - 1);
		}
		this.path = normalized;
	}

	public int getHistorySize() {
		return this.historySize;
	}

	public void setHistorySize(int historySize) {
		this.historySize = Math.max(1, Math.min(historySize, 500));
	}

	public String getApplicationName() {
		return this.applicationName;
	}

	public void setApplicationName(String applicationName) {
		this.applicationName = applicationName == null || applicationName.isBlank() ? null : applicationName.trim();
	}

	public String applicationLabel(String springApplicationName) {
		String raw = this.applicationName != null ? this.applicationName : springApplicationName;
		return formatLabel(raw);
	}

	static String formatLabel(String raw) {
		if (raw == null || raw.isBlank()) {
			return "";
		}
		String value = raw.trim();
		if (value.indexOf(' ') >= 0) {
			return value;
		}
		String[] parts = value.split("[-_]+");
		StringBuilder label = new StringBuilder();
		for (String part : parts) {
			if (part.isEmpty()) {
				continue;
			}
			if (label.length() > 0) {
				label.append(' ');
			}
			label.append(Character.toUpperCase(part.charAt(0)));
			if (part.length() > 1) {
				label.append(part.substring(1).toLowerCase(Locale.ROOT));
			}
		}
		return label.toString();
	}

}
