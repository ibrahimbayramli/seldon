package io.github.ibrahimbayramli.seldon.discovery;

import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.JobKey;
import org.quartz.JobListener;

import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.JobIds;

/**
 * Records Quartz run results without requiring host-application configuration.
 */
public class SeldonQuartzJobListener implements JobListener {

	public static final String NAME = "seldonJobListener";

	private final ExecutionTracker tracker;

	public SeldonQuartzJobListener(ExecutionTracker tracker) {
		this.tracker = tracker;
	}

	@Override
	public String getName() {
		return NAME;
	}

	@Override
	public void jobToBeExecuted(JobExecutionContext context) {
		this.tracker.started(id(context));
	}

	@Override
	public void jobExecutionVetoed(JobExecutionContext context) {
		// The job did not run; leave the previous record as-is.
	}

	@Override
	public void jobWasExecuted(JobExecutionContext context, JobExecutionException jobException) {
		String id = id(context);
		if (jobException != null) {
			this.tracker.failed(id, jobException);
		}
		else {
			this.tracker.succeeded(id);
		}
	}

	private static String id(JobExecutionContext context) {
		JobKey key = context.getJobDetail().getKey();
		return JobIds.quartz(key.getGroup(), key.getName());
	}

}
