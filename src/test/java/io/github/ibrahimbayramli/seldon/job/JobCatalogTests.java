package io.github.ibrahimbayramli.seldon.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

class JobCatalogTests {

	@Test
	void worksWhenOnlyScheduledJobsArePresent() {
		JobView ping = job("scheduled:Ping.ping", "Ping.ping", JobKind.SCHEDULED, "fixedDelay 1h");
		JobSource scheduledOnly = () -> List.of(ping);
		@SuppressWarnings("unchecked")
		ObjectProvider<JobSource> sources = mock(ObjectProvider.class);
		when(sources.orderedStream()).thenAnswer(invocation -> Stream.of(scheduledOnly));

		JobCatalog catalog = new JobCatalog(sources);

		assertThat(catalog.list()).containsExactly(ping);
		assertThat(catalog.require("scheduled:Ping.ping")).isEqualTo(ping);
	}

	@Test
	void filtersByNameTypeAndSchedule() {
		JobView ping = job("scheduled:Ping.ping", "Ping.ping", JobKind.SCHEDULED, "fixedDelay 1h");
		JobView nightly = job("scheduled:Nightly.nightly", "Nightly.nightly", JobKind.SCHEDULED, "0 0 3 * * *");
		@SuppressWarnings("unchecked")
		ObjectProvider<JobSource> sources = mock(ObjectProvider.class);
		when(sources.orderedStream()).thenAnswer(invocation -> Stream.of((JobSource) () -> List.of(ping, nightly)));

		JobCatalog catalog = new JobCatalog(sources);

		assertThat(catalog.list("ping")).extracting(JobView::name).containsExactly("Ping.ping");
		assertThat(catalog.list("0 0 3")).extracting(JobView::name).containsExactly("Nightly.nightly");
		assertThat(catalog.list("scheduled")).hasSize(2);
		assertThat(catalog.list(" ")).hasSize(2);
	}

	@Test
	void filtersByStatusAndKind() {
		JobView ping = new JobView("scheduled:Ping.ping", "Ping.ping", JobKind.SCHEDULED, "fixedDelay 1h",
				null, null, JobOutcome.SUCCESS, null, null, true, true, false);
		JobView inventory = new JobView("quartz:inventory", "inventory", JobKind.QUARTZ, "0 0 5 * * ?",
				null, null, JobOutcome.FAILED, "timeout", null, true, true, false);
		@SuppressWarnings("unchecked")
		ObjectProvider<JobSource> sources = mock(ObjectProvider.class);
		when(sources.orderedStream()).thenAnswer(invocation -> Stream.of((JobSource) () -> List.of(ping, inventory)));

		JobCatalog catalog = new JobCatalog(sources);

		assertThat(catalog.list(null, "failed", null)).extracting(JobView::name).containsExactly("inventory");
		assertThat(catalog.list(null, "success", "scheduled")).extracting(JobView::name).containsExactly("Ping.ping");
		assertThat(catalog.list(null, null, "quartz")).extracting(JobView::name).containsExactly("inventory");
	}

	@Test
	void pausedJobHasNoNextRun() {
		Instant next = Instant.parse("2026-08-30T12:00:00Z");
		JobView paused = new JobView("scheduled:Ping.ping", "Ping.ping", JobKind.SCHEDULED, "fixedDelay 1h",
				null, next, JobOutcome.NONE, null, null, true, true, true);
		JobView active = new JobView("scheduled:Ping.ping", "Ping.ping", JobKind.SCHEDULED, "fixedDelay 1h",
				null, next, JobOutcome.NONE, null, null, true, true, false);
		assertThat(paused.nextRunAt()).isNull();
		assertThat(paused.nextRunDisplay()).isNull();
		assertThat(active.nextRunAt()).isEqualTo(next);
	}

	private static JobView job(String id, String name, JobKind kind, String schedule) {
		return new JobView(id, name, kind, schedule, null, null, JobOutcome.NONE, null, null, true, true, false);
	}

}
