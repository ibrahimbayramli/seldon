package io.github.ibrahimbayramli.seldon.job;

/**
 * Pause flag for Spring Batch jobs launched through Seldon.
 */
public class BatchJobController implements JobController {

	private final PauseRegistry registry;

	public BatchJobController(PauseRegistry registry) {
		this.registry = registry;
	}

	@Override
	public boolean supports(String jobId) {
		return JobIds.isBatch(jobId);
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
