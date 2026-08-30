package io.github.ibrahimbayramli.seldon.job;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class ExecutionTrackerTests {

	private final ExecutionTracker tracker = new ExecutionTracker();

	@Test
	void recordsSuccessAfterStart() {
		this.tracker.started("job-a");
		this.tracker.succeeded("job-a");

		ExecutionTracker.Snapshot snapshot = this.tracker.last("job-a").orElseThrow();
		assertThat(snapshot.outcome()).isEqualTo(JobOutcome.SUCCESS);
		assertThat(snapshot.errorSummary()).isNull();
		assertThat(snapshot.fromUi()).isFalse();
		assertThat(snapshot.startedAt()).isNotNull();
		assertThat(snapshot.finishedAt()).isNotNull();
	}

	@Test
	void recordsFailureMessage() {
		this.tracker.failed("job-b", new IllegalStateException("  exploded \n twice "));

		ExecutionTracker.Snapshot snapshot = this.tracker.last("job-b").orElseThrow();
		assertThat(snapshot.outcome()).isEqualTo(JobOutcome.FAILED);
		assertThat(snapshot.errorSummary()).isEqualTo("exploded twice");
	}

	@Test
	void startedIsRunningUntilCompleted() {
		this.tracker.started("job-e");
		assertThat(this.tracker.last("job-e").orElseThrow().outcome()).isEqualTo(JobOutcome.RUNNING);
		assertThat(this.tracker.history("job-e")).isEmpty();
		this.tracker.succeeded("job-e");
		assertThat(this.tracker.last("job-e").orElseThrow().outcome()).isEqualTo(JobOutcome.SUCCESS);
	}

	@Test
	void emptyWhenNeverRun() {
		assertThat(this.tracker.last("missing")).isEmpty();
	}

	@Test
	void timestampPrefersFinish() {
		this.tracker.started("job-c");
		Instant started = this.tracker.last("job-c").orElseThrow().startedAt();
		this.tracker.succeeded("job-c");
		ExecutionTracker.Snapshot snapshot = this.tracker.last("job-c").orElseThrow();
		assertThat(snapshot.timestamp()).isEqualTo(snapshot.finishedAt());
		assertThat(snapshot.timestamp()).isAfterOrEqualTo(started);
	}

	@Test
	void keepsHistoryNewestFirst() {
		this.tracker.started("job-d");
		this.tracker.succeeded("job-d");
		this.tracker.started("job-d");
		this.tracker.failed("job-d", new IllegalStateException("nope"));

		assertThat(this.tracker.history("job-d")).hasSize(2);
		assertThat(this.tracker.history("job-d").get(0).outcome()).isEqualTo(JobOutcome.FAILED);
		assertThat(this.tracker.history("job-d").get(1).outcome()).isEqualTo(JobOutcome.SUCCESS);
		assertThat(this.tracker.history("job-d").get(0).durationMillis()).isNotNull();
	}

	@Test
	void uiTriggerIsRememberedThroughCompletion() {
		this.tracker.startedFromUi("job-ui");
		assertThat(this.tracker.last("job-ui").orElseThrow().fromUi()).isTrue();
		this.tracker.succeeded("job-ui");
		assertThat(this.tracker.last("job-ui").orElseThrow().fromUi()).isTrue();
		assertThat(this.tracker.history("job-ui").get(0).originKey()).isEqualTo("ui");
	}

}
