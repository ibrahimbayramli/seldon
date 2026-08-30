package io.github.ibrahimbayramli.seldon.discovery;

import java.util.List;
import java.util.UUID;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.beans.factory.ObjectProvider;

import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.JobIds;
import io.github.ibrahimbayramli.seldon.job.JobOutcome;
import io.github.ibrahimbayramli.seldon.job.JobRunner;
import io.github.ibrahimbayramli.seldon.job.NoSuchJobException;

/**
 * Launches a Spring Batch job through the host {@link JobOperator}.
 */
public class BatchJobRunner implements JobRunner {

	private final ObjectProvider<Job> jobs;
	private final ObjectProvider<JobOperator> operators;
	private final ExecutionTracker tracker;

	public BatchJobRunner(
			ObjectProvider<Job> jobs,
			ObjectProvider<JobOperator> operators,
			ExecutionTracker tracker) {
		this.jobs = jobs;
		this.operators = operators;
		this.tracker = tracker;
	}

	@Override
	public boolean supports(String jobId) {
		return JobIds.isBatch(jobId);
	}

	@Override
	public void run(String jobId) throws Exception {
		Job job = find(jobId);
		JobOperator operator = this.operators.getIfAvailable();
		if (operator == null) {
			throw new IllegalStateException("No JobOperator is available");
		}
		JobParameters parameters = new JobParametersBuilder()
				.addString("seldon.run", UUID.randomUUID().toString())
				.toJobParameters();
		this.tracker.startedFromUi(jobId);
		try {
			JobExecution execution = operator.start(job, parameters);
			if (execution.getStatus() != null && execution.getStatus().isUnsuccessful()) {
				Throwable failure = firstFailure(execution);
				this.tracker.failed(jobId, failure);
				if (failure instanceof Exception exception) {
					throw exception;
				}
				throw new IllegalStateException(failure);
			}
			this.tracker.succeeded(jobId);
		}
		catch (Exception ex) {
			if (this.tracker.last(jobId).map(snapshot -> snapshot.outcome() == JobOutcome.RUNNING).orElse(false)) {
				this.tracker.failed(jobId, ex);
			}
			throw ex;
		}
	}

	private Job find(String jobId) {
		String name = JobIds.batchName(jobId);
		for (Job job : this.jobs) {
			if (name.equals(job.getName())) {
				return job;
			}
		}
		throw new NoSuchJobException(jobId);
	}

	private static Throwable firstFailure(JobExecution execution) {
		List<Throwable> failures = execution.getAllFailureExceptions();
		if (failures != null && !failures.isEmpty()) {
			return failures.get(0);
		}
		return new IllegalStateException(execution.getExitStatus() != null
				? execution.getExitStatus().toString()
				: "Batch job failed");
	}

}
