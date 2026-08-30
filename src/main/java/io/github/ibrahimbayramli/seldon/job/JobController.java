package io.github.ibrahimbayramli.seldon.job;

/**
 * Pause and resume for one scheduling mechanism.
 */
public interface JobController {

	boolean supports(String jobId);

	boolean paused(String jobId);

	void pause(String jobId) throws Exception;

	void resume(String jobId) throws Exception;

}
