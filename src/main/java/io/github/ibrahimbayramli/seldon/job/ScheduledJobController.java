package io.github.ibrahimbayramli.seldon.job;

/**
 * Pause flag for Spring {@code @Scheduled} jobs.
 */
public class ScheduledJobController implements JobController {

	private final PauseRegistry registry;

	public ScheduledJobController(PauseRegistry registry) {
		this.registry = registry;
	}

	@Override
	public boolean supports(String jobId) {
		return JobIds.scheduled(jobId);
	}

	@Override
	public boolean paused(String jobId) {
		return this.registry.isPaused(jobId);
	}

	@Override
	public void pause(String jobId) {
		this.registry.pause(jobId);
	}

	@Override
	public void resume(String jobId) {
		this.registry.resume(jobId);
	}

}
