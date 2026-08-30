package io.github.ibrahimbayramli.seldon.discovery;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.quartz.CronTrigger;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.SimpleTrigger;
import org.quartz.Trigger;
import org.quartz.Trigger.TriggerState;
import org.quartz.impl.matchers.GroupMatcher;

import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.JobIds;
import io.github.ibrahimbayramli.seldon.job.JobKind;
import io.github.ibrahimbayramli.seldon.job.JobSource;
import io.github.ibrahimbayramli.seldon.job.JobView;
import io.github.ibrahimbayramli.seldon.job.LastRun;

/**
 * Reads jobs from a Quartz {@link Scheduler} when one is present.
 */
public class QuartzJobSource implements JobSource {

	private final Scheduler scheduler;
	private final ExecutionTracker tracker;

	public QuartzJobSource(Scheduler scheduler, ExecutionTracker tracker) {
		this.scheduler = scheduler;
		this.tracker = tracker;
	}

	@Override
	public List<JobView> list() {
		try {
			Set<JobKey> keys = this.scheduler.getJobKeys(GroupMatcher.anyJobGroup());
			List<JobView> jobs = new ArrayList<>(keys.size());
			for (JobKey key : keys) {
				jobs.add(toView(key));
			}
			return jobs;
		}
		catch (SchedulerException ex) {
			throw new IllegalStateException("Could not read Quartz jobs", ex);
		}
	}

	private JobView toView(JobKey key) throws SchedulerException {
		String id = JobIds.quartz(key.getGroup(), key.getName());
		List<? extends Trigger> triggers = this.scheduler.getTriggersOfJob(key);
		Instant previousFire = latest(triggers, Trigger::getPreviousFireTime);
		Instant nextFire = latest(triggers, Trigger::getNextFireTime);
		LastRun.Data lastRun = LastRun.fromQuartz(this.tracker.last(id), previousFire);
		return new JobView(
				id,
				key.getName(),
				JobKind.QUARTZ,
				schedule(triggers),
				lastRun.at(),
				nextFire,
				lastRun.outcome(),
				lastRun.errorSummary(),
				lastRun.durationMillis(),
				true,
				true,
				paused(triggers));
	}

	private boolean paused(List<? extends Trigger> triggers) throws SchedulerException {
		if (triggers.isEmpty()) {
			return false;
		}
		for (Trigger trigger : triggers) {
			TriggerState state = this.scheduler.getTriggerState(trigger.getKey());
			if (state == TriggerState.PAUSED) {
				return true;
			}
		}
		return false;
	}

	private static Instant latest(List<? extends Trigger> triggers, java.util.function.Function<Trigger, Date> getter) {
		Instant latest = null;
		for (Trigger trigger : triggers) {
			Date value = getter.apply(trigger);
			if (value == null) {
				continue;
			}
			Instant instant = value.toInstant();
			if (latest == null || instant.isAfter(latest)) {
				latest = instant;
			}
		}
		return latest;
	}

	private static String schedule(List<? extends Trigger> triggers) {
		if (triggers.isEmpty()) {
			return "";
		}
		return triggers.stream().map(QuartzJobSource::describe).collect(Collectors.joining(", "));
	}

	private static String describe(Trigger trigger) {
		if (trigger instanceof CronTrigger cronTrigger) {
			return cronTrigger.getCronExpression();
		}
		if (trigger instanceof SimpleTrigger simpleTrigger) {
			long repeat = simpleTrigger.getRepeatInterval();
			if (repeat <= 0) {
				return "simple";
			}
			return "every " + repeat + "ms";
		}
		return trigger.getKey().getName();
	}

}
