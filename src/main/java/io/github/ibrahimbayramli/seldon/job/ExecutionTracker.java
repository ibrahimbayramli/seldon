package io.github.ibrahimbayramli.seldon.job;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-process record of the most recent run and a short history for each job.
 */
public class ExecutionTracker {

	public record Snapshot(Instant startedAt, Instant finishedAt, JobOutcome outcome, String errorSummary, boolean fromUi) {

		public Instant timestamp() {
			return this.finishedAt != null ? this.finishedAt : this.startedAt;
		}

		public Long durationMillis() {
			if (this.startedAt == null || this.finishedAt == null) {
				return null;
			}
			return Math.max(0, Duration.between(this.startedAt, this.finishedAt).toMillis());
		}

		public String startedDisplay() {
			return format(this.startedAt);
		}

		public String finishedDisplay() {
			return format(this.finishedAt);
		}

		public String durationDisplay() {
			return DurationFormats.format(durationMillis());
		}

		public String outcomeKey() {
			return this.outcome.name().toLowerCase();
		}

		public String originKey() {
			return this.fromUi ? "ui" : "auto";
		}

		private static String format(Instant instant) {
			return instant == null ? null
					: DateTimeFormatter.ofPattern("yyyy-MM-dd'\u00A0'HH:mm:ss").withZone(ZoneId.systemDefault())
							.format(instant);
		}

	}

	private final int historySize;
	private final ConcurrentHashMap<String, Snapshot> last = new ConcurrentHashMap<>();
	private final ConcurrentHashMap<String, List<Snapshot>> history = new ConcurrentHashMap<>();
	private final Set<String> uiTriggers = ConcurrentHashMap.newKeySet();

	public ExecutionTracker() {
		this(50);
	}

	public ExecutionTracker(int historySize) {
		this.historySize = Math.max(1, historySize);
	}

	public void started(String jobId) {
		boolean fromUi = this.uiTriggers.remove(jobId);
		Snapshot previous = this.last.get(jobId);
		if (!fromUi && previous != null && previous.outcome() == JobOutcome.RUNNING && previous.fromUi()) {
			fromUi = true;
		}
		this.last.put(jobId, new Snapshot(Instant.now(), null, JobOutcome.RUNNING, null, fromUi));
	}

	public void startedFromUi(String jobId) {
		this.uiTriggers.add(jobId);
		started(jobId);
	}

	public void succeeded(String jobId) {
		append(jobId, complete(jobId, JobOutcome.SUCCESS, null));
	}

	public void failed(String jobId, Throwable error) {
		append(jobId, complete(jobId, JobOutcome.FAILED, Throwables.summary(error)));
	}

	public Optional<Snapshot> last(String jobId) {
		return Optional.ofNullable(this.last.get(jobId));
	}

	public List<Snapshot> history(String jobId) {
		List<Snapshot> records = this.history.get(jobId);
		return records == null ? List.of() : List.copyOf(records);
	}

	private Snapshot complete(String jobId, JobOutcome outcome, String errorSummary) {
		Snapshot previous = this.last.get(jobId);
		Instant startedAt = previous != null && previous.startedAt() != null ? previous.startedAt() : Instant.now();
		boolean fromUi = previous != null && previous.fromUi();
		Snapshot snapshot = new Snapshot(startedAt, Instant.now(), outcome, errorSummary, fromUi);
		this.last.put(jobId, snapshot);
		return snapshot;
	}

	private void append(String jobId, Snapshot snapshot) {
		if (snapshot.outcome() == JobOutcome.RUNNING) {
			return;
		}
		this.history.compute(jobId, (key, existing) -> {
			List<Snapshot> next = existing == null ? new ArrayList<>() : new ArrayList<>(existing);
			next.add(0, snapshot);
			if (next.size() > this.historySize) {
				next = new ArrayList<>(next.subList(0, this.historySize));
			}
			return List.copyOf(next);
		});
	}

}
