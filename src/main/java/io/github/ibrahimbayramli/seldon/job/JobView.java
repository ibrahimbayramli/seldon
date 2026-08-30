package io.github.ibrahimbayramli.seldon.job;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * A job as shown in the panel and JSON API.
 */
public record JobView(
		String id,
		String name,
		JobKind kind,
		String schedule,
		Instant lastRunAt,
		Instant nextRunAt,
		JobOutcome outcome,
		String errorSummary,
		Long lastDurationMillis,
		boolean triggerable,
		boolean pausable,
		boolean paused) {

	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("yyyy-MM-dd'\u00A0'HH:mm:ss")
			.withZone(ZoneId.systemDefault());

	public JobView {
		if (paused) {
			nextRunAt = null;
		}
	}

	public String kindKey() {
		return this.kind.name().toLowerCase();
	}

	public String outcomeKey() {
		return this.outcome.name().toLowerCase();
	}

	public String lastRunDisplay() {
		return display(this.lastRunAt);
	}

	public String nextRunDisplay() {
		return display(this.nextRunAt);
	}

	public String durationDisplay() {
		return DurationFormats.format(this.lastDurationMillis);
	}

	public boolean failed() {
		return this.outcome == JobOutcome.FAILED;
	}

	public boolean running() {
		return this.outcome == JobOutcome.RUNNING;
	}

	public String searchText() {
		String text = this.name + " " + this.kindKey() + " " + this.kind.name() + " " + this.schedule + " " + this.id;
		if (running()) {
			text += " running";
		}
		if (failed()) {
			text += " failed";
		}
		return text.toLowerCase();
	}

	private static String display(Instant instant) {
		return instant == null ? null : CLOCK.format(instant);
	}

}
