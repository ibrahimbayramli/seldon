package io.github.ibrahimbayramli.seldon.job;

/**
 * Raised when a trigger request refers to a job Seldon does not know.
 */
public class NoSuchJobException extends RuntimeException {

	private final String jobId;

	public NoSuchJobException(String jobId) {
		super("No job with id '" + jobId + "'");
		this.jobId = jobId;
	}

	public String getJobId() {
		return this.jobId;
	}

}
