package io.github.ibrahimbayramli.seldon.job;

import org.springframework.beans.factory.ObjectProvider;

/**
 * Dispatches a UI trigger to the runner that owns the job.
 */
public class JobTriggerService {

	private final ObjectProvider<JobRunner> runners;

	public JobTriggerService(ObjectProvider<JobRunner> runners) {
		this.runners = runners;
	}

	public void trigger(String jobId) throws Exception {
		for (JobRunner runner : this.runners) {
			if (runner.supports(jobId)) {
				runner.run(jobId);
				return;
			}
		}
		throw new NoSuchJobException(jobId);
	}

}
