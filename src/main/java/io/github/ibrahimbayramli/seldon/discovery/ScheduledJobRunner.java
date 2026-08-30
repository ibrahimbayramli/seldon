package io.github.ibrahimbayramli.seldon.discovery;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.config.ScheduledTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.scheduling.config.Task;

import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.JobIds;
import io.github.ibrahimbayramli.seldon.job.JobRunner;
import io.github.ibrahimbayramli.seldon.job.NoSuchJobException;

/**
 * Invokes a Spring scheduled method on demand.
 */
public class ScheduledJobRunner implements JobRunner {

	private final ObjectProvider<ScheduledTaskHolder> holders;
	private final ExecutionTracker tracker;

	public ScheduledJobRunner(ObjectProvider<ScheduledTaskHolder> holders, ExecutionTracker tracker) {
		this.holders = holders;
		this.tracker = tracker;
	}

	@Override
	public boolean supports(String jobId) {
		return JobIds.scheduled(jobId);
	}

	@Override
	public void run(String jobId) throws Exception {
		Task task = find(jobId);
		this.tracker.startedFromUi(jobId);
		try {
			ScheduledTasks.invoke(task);
			this.tracker.succeeded(jobId);
		}
		catch (Exception ex) {
			Throwable cause = unwrap(ex);
			this.tracker.failed(jobId, cause);
			if (cause instanceof Exception exception) {
				throw exception;
			}
			if (cause instanceof Error error) {
				throw error;
			}
			throw ex;
		}
	}

	private Task find(String jobId) {
		for (ScheduledTaskHolder holder : this.holders) {
			for (ScheduledTask scheduledTask : holder.getScheduledTasks()) {
				Task task = scheduledTask.getTask();
				if (jobId.equals(ScheduledTasks.id(task))) {
					return task;
				}
			}
		}
		throw new NoSuchJobException(jobId);
	}

	private static Throwable unwrap(Throwable error) {
		if (error instanceof java.lang.reflect.InvocationTargetException invocation
				&& invocation.getTargetException() != null) {
			return invocation.getTargetException();
		}
		return error;
	}

}
