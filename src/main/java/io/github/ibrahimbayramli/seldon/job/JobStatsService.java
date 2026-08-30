package io.github.ibrahimbayramli.seldon.job;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Builds dashboard totals from the live catalog and each job's history.
 */
public class JobStatsService {

	private final JobCatalog catalog;
	private final JobHistoryService history;

	public JobStatsService(JobCatalog catalog, JobHistoryService history) {
		this.catalog = catalog;
		this.history = history;
	}

	public JobStats snapshot() {
		return snapshot(this.catalog.list());
	}

	public JobStats snapshot(List<JobView> jobs) {
		int succeeded = 0;
		int failed = 0;
		int running = 0;
		int never = 0;
		int paused = 0;
		int scheduled = 0;
		int quartz = 0;
		int batch = 0;
		List<JobView> runningJobs = new ArrayList<>();
		List<JobStats.HistoryBar> bars = new ArrayList<>();
		for (JobView job : jobs) {
			switch (job.outcome()) {
				case SUCCESS -> succeeded++;
				case FAILED -> failed++;
				case RUNNING -> running++;
				case NONE -> never++;
			}
			switch (job.kind()) {
				case SCHEDULED -> scheduled++;
				case QUARTZ -> quartz++;
				case BATCH -> batch++;
			}
			if (job.paused()) {
				paused++;
			}
			if (job.running()) {
				runningJobs.add(job);
			}
			int ok = 0;
			int fail = 0;
			List<ExecutionTracker.Snapshot> records = this.history.history(job.id());
			for (ExecutionTracker.Snapshot snapshot : records) {
				if (snapshot.outcome() == JobOutcome.SUCCESS) {
					ok++;
				}
				else if (snapshot.outcome() == JobOutcome.FAILED) {
					fail++;
				}
			}
			if (ok + fail > 0) {
				boolean lastFromUi = records.get(0).fromUi();
				bars.add(new JobStats.HistoryBar(job.id(), job.name(), ok, fail, lastFromUi, job.kind()));
			}
		}
		runningJobs.sort(Comparator.comparing(JobView::name, String.CASE_INSENSITIVE_ORDER));
		bars.sort(Comparator.comparingInt(JobStats.HistoryBar::failed).reversed()
				.thenComparing(JobStats.HistoryBar::name, String.CASE_INSENSITIVE_ORDER));
		return new JobStats(jobs.size(), succeeded, failed, running, never, paused, scheduled, quartz, batch,
				List.copyOf(runningJobs), List.copyOf(bars));
	}

}
