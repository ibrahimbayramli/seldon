package io.github.ibrahimbayramli.seldon.job;

import java.time.Instant;
import java.util.Optional;

import org.springframework.scheduling.config.TaskExecutionOutcome;

/**
 * Picks the freshest last-run data from Seldon's tracker and, when present, Spring's own task outcome.
 */
public final class LastRun {

	public record Data(Instant at, JobOutcome outcome, String errorSummary, Long durationMillis) {

		public static Data none() {
			return new Data(null, JobOutcome.NONE, null, null);
		}

	}

	private LastRun() {
	}

	public static Data of(Optional<ExecutionTracker.Snapshot> tracked) {
		return tracked.map(LastRun::fromSnapshot).orElse(Data.none());
	}

	public static Data of(Optional<ExecutionTracker.Snapshot> tracked, TaskExecutionOutcome nativeOutcome) {
		Data fromTracker = tracked.map(LastRun::fromSnapshot).orElse(null);
		if (isRunning(fromTracker)) {
			return fromTracker;
		}
		Data fromNative = fromNative(nativeOutcome);
		if (isRunning(fromNative)) {
			return fromNative;
		}
		if (fromTracker == null) {
			return fromNative;
		}
		if (fromNative.at() == null) {
			return fromTracker;
		}
		if (fromTracker.at() == null) {
			return fromNative;
		}
		return fromTracker.at().isBefore(fromNative.at()) ? fromNative : fromTracker;
	}

	public static Data fromQuartz(Optional<ExecutionTracker.Snapshot> tracked, Instant previousFireTime) {
		Data fromTracker = tracked.map(LastRun::fromSnapshot).orElse(null);
		if (isRunning(fromTracker)) {
			return fromTracker;
		}
		if (fromTracker != null && fromTracker.at() != null) {
			return fromTracker;
		}
		if (previousFireTime != null) {
			return new Data(previousFireTime, JobOutcome.NONE, null, null);
		}
		return fromTracker != null ? fromTracker : Data.none();
	}

	public static Data fromSnapshot(ExecutionTracker.Snapshot snapshot) {
		return new Data(snapshot.timestamp(), snapshot.outcome(), snapshot.errorSummary(), snapshot.durationMillis());
	}

	public static boolean isRunning(Data data) {
		return data != null && data.outcome() == JobOutcome.RUNNING;
	}

	private static Data fromNative(TaskExecutionOutcome outcome) {
		if (outcome == null || outcome.status() == TaskExecutionOutcome.Status.NONE) {
			return Data.none();
		}
		JobOutcome mapped = switch (outcome.status()) {
			case STARTED -> JobOutcome.RUNNING;
			case SUCCESS -> JobOutcome.SUCCESS;
			case ERROR -> JobOutcome.FAILED;
			case NONE -> JobOutcome.NONE;
		};
		return new Data(outcome.executionTime(), mapped, Throwables.summary(outcome.throwable()), null);
	}

}
