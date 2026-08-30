package io.github.ibrahimbayramli.seldon.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

class JobStatsServiceTests {

	@Test
	void countsLastRunOutcomesAndHistory() {
		JobView ok = job("scheduled:ok", "ok", JobOutcome.SUCCESS, false);
		JobView fail = job("scheduled:fail", "fail", JobOutcome.FAILED, false);
		JobView run = job("scheduled:run", "run", JobOutcome.RUNNING, false);
		JobView idle = job("scheduled:idle", "idle", JobOutcome.NONE, true);
		JobCatalog catalog = catalogOf(ok, fail, run, idle);
		JobHistoryService history = mock(JobHistoryService.class);
		when(history.history(ok.id())).thenReturn(List.of(
				snapshot(JobOutcome.SUCCESS),
				snapshot(JobOutcome.SUCCESS),
				snapshot(JobOutcome.FAILED)));
		when(history.history(fail.id())).thenReturn(List.of(snapshot(JobOutcome.FAILED)));
		when(history.history(run.id())).thenReturn(List.of());
		when(history.history(idle.id())).thenReturn(List.of());

		JobStats stats = new JobStatsService(catalog, history).snapshot();

		assertThat(stats.total()).isEqualTo(4);
		assertThat(stats.succeeded()).isEqualTo(1);
		assertThat(stats.failed()).isEqualTo(1);
		assertThat(stats.running()).isEqualTo(1);
		assertThat(stats.never()).isEqualTo(1);
		assertThat(stats.paused()).isEqualTo(1);
		assertThat(stats.scheduled()).isEqualTo(4);
		assertThat(stats.quartz()).isZero();
		assertThat(stats.batch()).isZero();
		assertThat(stats.runningJobs()).extracting(JobView::name).containsExactly("run");
		assertThat(stats.hasHistory()).isTrue();
		assertThat(stats.history()).extracting(JobStats.HistoryBar::name).containsExactly("fail", "ok");
		assertThat(stats.history().get(1).succeeded()).isEqualTo(2);
		assertThat(stats.history().get(1).failed()).isEqualTo(1);
		assertThat(stats.succeededPercent() + stats.failedPercent() + stats.runningPercent() + stats.neverPercent())
				.isEqualTo(100);
	}

	@SuppressWarnings("unchecked")
	private static JobCatalog catalogOf(JobView... jobs) {
		ObjectProvider<JobSource> sources = mock(ObjectProvider.class);
		when(sources.orderedStream()).thenAnswer(invocation -> Stream.of((JobSource) () -> List.of(jobs)));
		return new JobCatalog(sources);
	}

	private static JobView job(String id, String name, JobOutcome outcome, boolean paused) {
		return new JobView(id, name, JobKind.SCHEDULED, "0 0 * * * *", Instant.parse("2026-08-30T12:00:00Z"), null,
				outcome, null, 12L, true, true, paused);
	}

	private static ExecutionTracker.Snapshot snapshot(JobOutcome outcome) {
		Instant start = Instant.parse("2026-08-30T12:00:00Z");
		return new ExecutionTracker.Snapshot(start, start.plusMillis(8), outcome, null, false);
	}

}
