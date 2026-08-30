package io.github.ibrahimbayramli.seldon.discovery;

import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.impl.matchers.GroupMatcher;

import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.JobIds;
import io.github.ibrahimbayramli.seldon.job.JobRunner;
import io.github.ibrahimbayramli.seldon.job.NoSuchJobException;

/**
 * Fires a Quartz job immediately through its {@link Scheduler}.
 */
public class QuartzJobRunner implements JobRunner {

	private final Scheduler scheduler;
	private final ExecutionTracker tracker;

	public QuartzJobRunner(Scheduler scheduler, ExecutionTracker tracker) {
		this.scheduler = scheduler;
		this.tracker = tracker;
	}

	@Override
	public boolean supports(String jobId) {
		return JobIds.quartz(jobId);
	}

	@Override
	public void run(String jobId) throws Exception {
		JobKey key = find(jobId);
		this.tracker.startedFromUi(jobId);
		this.scheduler.triggerJob(key);
	}

	private JobKey find(String jobId) throws SchedulerException {
		for (JobKey key : this.scheduler.getJobKeys(GroupMatcher.anyJobGroup())) {
			if (jobId.equals(JobIds.quartz(key.getGroup(), key.getName()))) {
				return key;
			}
		}
		throw new NoSuchJobException(jobId);
	}

}
