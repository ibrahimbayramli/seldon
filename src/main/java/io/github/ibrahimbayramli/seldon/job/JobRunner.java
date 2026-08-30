package io.github.ibrahimbayramli.seldon.job;

/**
 * Triggers a job that this runner understands.
 */
public interface JobRunner {

	boolean supports(String jobId);

	void run(String jobId) throws Exception;

}
