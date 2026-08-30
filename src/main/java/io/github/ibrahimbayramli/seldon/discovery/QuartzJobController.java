package io.github.ibrahimbayramli.seldon.discovery;

import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.Trigger;
import org.quartz.Trigger.TriggerState;
import org.quartz.impl.matchers.GroupMatcher;

import io.github.ibrahimbayramli.seldon.job.JobController;
import io.github.ibrahimbayramli.seldon.job.JobIds;
import io.github.ibrahimbayramli.seldon.job.NoSuchJobException;

/**
 * Native Quartz pause and resume.
 */
public class QuartzJobController implements JobController {

	private final Scheduler scheduler;

	public QuartzJobController(Scheduler scheduler) {
		this.scheduler = scheduler;
	}

	@Override
	public boolean supports(String jobId) {
		return JobIds.quartz(jobId);
	}

	@Override
	public boolean paused(String jobId) {
		try {
			JobKey key = find(jobId);
			for (Trigger trigger : this.scheduler.getTriggersOfJob(key)) {
				if (this.scheduler.getTriggerState(trigger.getKey()) == TriggerState.PAUSED) {
					return true;
				}
			}
			return false;
		}
		catch (SchedulerException ex) {
			throw new IllegalStateException("Could not read Quartz trigger state", ex);
		}
	}

	@Override
	public void pause(String jobId) throws SchedulerException {
		this.scheduler.pauseJob(find(jobId));
	}

	@Override
	public void resume(String jobId) throws SchedulerException {
		this.scheduler.resumeJob(find(jobId));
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
