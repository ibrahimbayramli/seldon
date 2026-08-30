package io.github.ibrahimbayramli.seldon.job;

public final class Throwables {

	private Throwables() {
	}

	public static String summary(Throwable error) {
		if (error == null) {
			return null;
		}
		Throwable root = error;
		while (root.getCause() != null && root.getCause() != root) {
			root = root.getCause();
		}
		String message = root.getMessage();
		if (message == null || message.isBlank()) {
			message = root.getClass().getSimpleName();
		}
		message = message.replaceAll("\\s+", " ").trim();
		if (message.length() > 180) {
			return message.substring(0, 177) + "...";
		}
		return message;
	}

}
