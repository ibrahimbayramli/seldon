package io.github.ibrahimbayramli.seldon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.JobCatalog;
import io.github.ibrahimbayramli.seldon.job.JobControlService;
import io.github.ibrahimbayramli.seldon.job.JobHistoryService;
import io.github.ibrahimbayramli.seldon.job.JobKind;
import io.github.ibrahimbayramli.seldon.job.JobOutcome;
import io.github.ibrahimbayramli.seldon.job.JobTriggerService;
import io.github.ibrahimbayramli.seldon.job.JobView;
import io.github.ibrahimbayramli.seldon.testapp.InventoryJob;
import io.github.ibrahimbayramli.seldon.testapp.SampleJobs;
import io.github.ibrahimbayramli.seldon.testapp.SeldonTestApplication;

@SpringBootTest(classes = SeldonTestApplication.class)
class SeldonJobCatalogTests {

	@Autowired
	private JobCatalog catalog;

	@Autowired
	private JobTriggerService triggers;

	@Autowired
	private SampleJobs sampleJobs;

	@Autowired
	private JobControlService controls;

	@Autowired
	private JobHistoryService history;

	@Autowired
	private ExecutionTracker tracker;

	@Test
	void discoversScheduledQuartzAndBatchJobs() {
		List<JobView> jobs = this.catalog.list();
		assertThat(jobs).extracting(JobView::name)
				.contains("SampleJobs.nightly", "SampleJobs.ping", "SampleJobs.flaky", "SampleJobs.slow", "inventory",
						"purge");
		assertThat(job("SampleJobs.ping").kind()).isEqualTo(JobKind.SCHEDULED);
		assertThat(job("SampleJobs.ping").schedule()).isEqualTo("fixedDelay 1h");
		assertThat(job("SampleJobs.nightly").schedule()).isEqualTo("0 0 3 * * *");
		assertThat(job("inventory").kind()).isEqualTo(JobKind.QUARTZ);
		assertThat(job("inventory").schedule()).isEqualTo("0 0 5 * * ?");
		assertThat(job("purge").kind()).isEqualTo(JobKind.BATCH);
	}

	@Test
	void searchFiltersJobs() {
		assertThat(this.catalog.list("inventory")).extracting(JobView::name).containsExactly("inventory");
		assertThat(this.catalog.list("batch")).extracting(JobView::kind).contains(JobKind.BATCH);
	}

	@Test
	void cronJobsExposeNextRun() {
		assertThat(job("SampleJobs.nightly").nextRunAt()).isNotNull();
		assertThat(job("inventory").nextRunAt()).isNotNull();
	}

	@Test
	void startedJobShowsAsRunning() {
		JobView ping = job("SampleJobs.ping");
		this.tracker.started(ping.id());
		try {
			assertThat(job("SampleJobs.ping").outcome()).isEqualTo(JobOutcome.RUNNING);
			assertThat(job("SampleJobs.ping").running()).isTrue();
		}
		finally {
			this.tracker.succeeded(ping.id());
		}
	}

	@Test
	void unusedJobsHaveNoRunData() {
		JobView nightly = job("SampleJobs.nightly");
		assertThat(nightly.lastRunAt()).isNull();
		assertThat(nightly.outcome()).isEqualTo(JobOutcome.NONE);
	}

	@Test
	void triggeringScheduledJobRecordsSuccess() throws Exception {
		int before = this.sampleJobs.pingCount();
		JobView ping = job("SampleJobs.ping");
		this.triggers.trigger(ping.id());
		assertThat(this.sampleJobs.pingCount()).isEqualTo(before + 1);
		assertThat(this.tracker.last(ping.id()).orElseThrow().outcome()).isEqualTo(JobOutcome.SUCCESS);
		assertThat(job("SampleJobs.ping").outcome()).isEqualTo(JobOutcome.SUCCESS);
		assertThat(job("SampleJobs.ping").lastRunAt()).isNotNull();
		assertThat(this.history.history(ping.id())).isNotEmpty();
		assertThat(this.history.history(ping.id()).get(0).outcome()).isEqualTo(JobOutcome.SUCCESS);
		assertThat(this.history.history(ping.id()).get(0).fromUi()).isTrue();
	}

	@Test
	void triggeringFailingJobRecordsFailure() {
		JobView flaky = job("SampleJobs.flaky");
		assertThatThrownBy(() -> this.triggers.trigger(flaky.id()))
				.isInstanceOf(IllegalStateException.class)
				.hasMessage("sample failure");
		assertThat(job("SampleJobs.flaky").outcome()).isEqualTo(JobOutcome.FAILED);
		assertThat(job("SampleJobs.flaky").errorSummary()).isEqualTo("sample failure");
	}

	@Test
	void pauseAndResumeScheduledJob() throws Exception {
		JobView ping = job("SampleJobs.ping");
		assertThat(job("SampleJobs.ping").nextRunAt()).isNotNull();
		this.controls.pause(ping.id());
		assertThat(job("SampleJobs.ping").paused()).isTrue();
		assertThat(job("SampleJobs.ping").nextRunAt()).isNull();
		this.controls.resume(ping.id());
		assertThat(job("SampleJobs.ping").paused()).isFalse();
		assertThat(job("SampleJobs.ping").nextRunAt()).isNotNull();
	}

	@Test
	void pauseAndResumeQuartzJob() throws Exception {
		JobView inventory = job("inventory");
		assertThat(job("inventory").nextRunAt()).isNotNull();
		this.controls.pause(inventory.id());
		assertThat(job("inventory").paused()).isTrue();
		assertThat(job("inventory").nextRunAt()).isNull();
		this.controls.resume(inventory.id());
		assertThat(job("inventory").paused()).isFalse();
		assertThat(job("inventory").nextRunAt()).isNotNull();
	}

	@Test
	void triggeringBatchJobRecordsSuccess() throws Exception {
		JobView purge = job("purge");
		this.triggers.trigger(purge.id());
		assertThat(job("purge").outcome()).isEqualTo(JobOutcome.SUCCESS);
		assertThat(this.history.history(purge.id())).isNotEmpty();
	}

	@Test
	void triggeringQuartzJobRunsIt() throws Exception {
		InventoryJob.reset();
		JobView inventory = job("inventory");
		this.triggers.trigger(inventory.id());
		awaitInventoryRun();
		assertThat(InventoryJob.runCount()).isGreaterThanOrEqualTo(1);
		assertThat(this.tracker.last(inventory.id()).orElseThrow().outcome()).isEqualTo(JobOutcome.SUCCESS);
	}

	private JobView job(String name) {
		return this.catalog.list().stream()
				.filter(candidate -> name.equals(candidate.name()))
				.findFirst()
				.orElseThrow(() -> new AssertionError("Missing job " + name));
	}

	private static void awaitInventoryRun() throws InterruptedException {
		for (int i = 0; i < 40; i++) {
			if (InventoryJob.runCount() > 0) {
				return;
			}
			Thread.sleep(50);
		}
	}

}
