package io.github.ibrahimbayramli.seldon.discovery;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.config.ScheduledTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.scheduling.config.Task;

import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.JobKind;
import io.github.ibrahimbayramli.seldon.job.JobSource;
import io.github.ibrahimbayramli.seldon.job.JobView;
import io.github.ibrahimbayramli.seldon.job.LastRun;
import io.github.ibrahimbayramli.seldon.job.PauseRegistry;

/**
 * Reads Spring {@code @Scheduled} tasks and programmatically registered scheduled tasks.
 */
public class ScheduledJobSource implements JobSource {

	private final ObjectProvider<ScheduledTaskHolder> holders;
	private final ExecutionTracker tracker;
	private final PauseRegistry pauses;

	public ScheduledJobSource(
			ObjectProvider<ScheduledTaskHolder> holders,
			ExecutionTracker tracker,
			PauseRegistry pauses) {
		this.holders = holders;
		this.tracker = tracker;
		this.pauses = pauses;
	}

	@Override
	public List<JobView> list() {
		List<JobView> jobs = new ArrayList<>();
		this.holders.forEach(holder -> {
			for (ScheduledTask scheduledTask : holder.getScheduledTasks()) {
				jobs.add(toView(scheduledTask));
			}
		});
		return jobs;
	}

	private JobView toView(ScheduledTask scheduledTask) {
		Task task = scheduledTask.getTask();
		String id = ScheduledTasks.id(task);
		LastRun.Data lastRun = LastRun.of(this.tracker.last(id), task.getLastExecutionOutcome());
		return new JobView(
				id,
				ScheduledTasks.name(task),
				JobKind.SCHEDULED,
				ScheduledTasks.schedule(task),
				lastRun.at(),
				scheduledTask.nextExecution(),
				lastRun.outcome(),
				lastRun.errorSummary(),
				lastRun.durationMillis(),
				ScheduledTasks.triggerable(task),
				true,
				this.pauses.isPaused(id));
	}

}
