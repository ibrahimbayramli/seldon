package io.github.ibrahimbayramli.seldon.discovery;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.beans.factory.ObjectProvider;

import io.github.ibrahimbayramli.seldon.SeldonProperties;
import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.JobHistorySource;
import io.github.ibrahimbayramli.seldon.job.JobIds;
import io.github.ibrahimbayramli.seldon.job.JobKind;
import io.github.ibrahimbayramli.seldon.job.JobOutcome;
import io.github.ibrahimbayramli.seldon.job.JobSource;
import io.github.ibrahimbayramli.seldon.job.JobView;
import io.github.ibrahimbayramli.seldon.job.LastRun;
import io.github.ibrahimbayramli.seldon.job.PauseRegistry;
import io.github.ibrahimbayramli.seldon.job.Throwables;

/**
 * Reads Spring Batch {@link Job} beans when Batch is on the classpath.
 */
public class BatchJobSource implements JobSource, JobHistorySource {

	private final ObjectProvider<Job> jobs;
	private final ObjectProvider<JobRepository> repositories;
	private final ExecutionTracker tracker;
	private final PauseRegistry pauses;
	private final int historySize;

	public BatchJobSource(
			ObjectProvider<Job> jobs,
			ObjectProvider<JobRepository> repositories,
			ExecutionTracker tracker,
			PauseRegistry pauses,
			SeldonProperties properties) {
		this.jobs = jobs;
		this.repositories = repositories;
		this.tracker = tracker;
		this.pauses = pauses;
		this.historySize = properties.getHistorySize();
	}

	@Override
	public List<JobView> list() {
		List<JobView> views = new ArrayList<>();
		this.jobs.forEach(job -> views.add(toView(job)));
		return views;
	}

	@Override
	public boolean supports(String jobId) {
		return JobIds.isBatch(jobId);
	}

	@Override
	public List<ExecutionTracker.Snapshot> history(String jobId) {
		JobRepository repository = this.repositories.getIfAvailable();
		if (repository == null) {
			return this.tracker.history(jobId);
		}
		List<ExecutionTracker.Snapshot> records = new ArrayList<>();
		String name = JobIds.batchName(jobId);
		for (JobInstance instance : repository.getJobInstances(name, 0, this.historySize)) {
			records.addAll(repository.getJobExecutions(instance).stream().map(BatchJobSource::toSnapshot).toList());
		}
		records.sort(Comparator.comparing(ExecutionTracker.Snapshot::timestamp,
				Comparator.nullsLast(Comparator.reverseOrder())));
		if (records.size() > this.historySize) {
			records = new ArrayList<>(records.subList(0, this.historySize));
		}
		return records.isEmpty() ? this.tracker.history(jobId) : List.copyOf(records);
	}

	private JobView toView(Job job) {
		String id = JobIds.batch(job.getName());
		LastRun.Data tracked = LastRun.of(this.tracker.last(id));
		if (LastRun.isRunning(tracked)) {
			return new JobView(
					id,
					job.getName(),
					JobKind.BATCH,
					"",
					tracked.at(),
					null,
					tracked.outcome(),
					tracked.errorSummary(),
					tracked.durationMillis(),
					true,
					true,
					this.pauses.isPaused(id));
		}
		List<ExecutionTracker.Snapshot> history = history(id);
		LastRun.Data lastRun = history.isEmpty() ? tracked : LastRun.fromSnapshot(history.get(0));
		return new JobView(
				id,
				job.getName(),
				JobKind.BATCH,
				"",
				lastRun.at(),
				null,
				lastRun.outcome(),
				lastRun.errorSummary(),
				lastRun.durationMillis(),
				true,
				true,
				this.pauses.isPaused(id));
	}

	private static ExecutionTracker.Snapshot toSnapshot(JobExecution execution) {
		Instant started = instant(execution.getStartTime() != null ? execution.getStartTime() : execution.getCreateTime());
		Instant finished = instant(execution.getEndTime());
		return new ExecutionTracker.Snapshot(started, finished, outcome(execution.getStatus()), error(execution),
				fromUi(execution));
	}

	private static JobOutcome outcome(BatchStatus status) {
		if (status == null) {
			return JobOutcome.NONE;
		}
		if (status.isRunning()) {
			return JobOutcome.RUNNING;
		}
		if (status == BatchStatus.COMPLETED) {
			return JobOutcome.SUCCESS;
		}
		if (status.isUnsuccessful()) {
			return JobOutcome.FAILED;
		}
		return JobOutcome.NONE;
	}

	private static String error(JobExecution execution) {
		List<Throwable> failures = execution.getAllFailureExceptions();
		if (failures == null || failures.isEmpty()) {
			return null;
		}
		return Throwables.summary(failures.get(0));
	}

	private static boolean fromUi(JobExecution execution) {
		if (execution.getJobParameters() == null) {
			return false;
		}
		String marker = execution.getJobParameters().getString("seldon.run");
		return marker != null && !marker.isBlank();
	}

	private static Instant instant(LocalDateTime value) {
		return value == null ? null : value.atZone(ZoneId.systemDefault()).toInstant();
	}

}
