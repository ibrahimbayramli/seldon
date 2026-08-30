package io.github.ibrahimbayramli.seldon.job;

import java.util.List;

/**
 * Optional extra history for a job type (for example Spring Batch's JobExplorer).
 */
public interface JobHistorySource {

	boolean supports(String jobId);

	List<ExecutionTracker.Snapshot> history(String jobId);

}
