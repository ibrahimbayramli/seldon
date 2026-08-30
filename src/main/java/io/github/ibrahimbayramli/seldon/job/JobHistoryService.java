package io.github.ibrahimbayramli.seldon.job;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;

/**
 * Resolves execution history from Seldon's tracker or a richer native store.
 */
public class JobHistoryService {

	private final ExecutionTracker tracker;
	private final ObjectProvider<JobHistorySource> sources;

	public JobHistoryService(ExecutionTracker tracker, ObjectProvider<JobHistorySource> sources) {
		this.tracker = tracker;
		this.sources = sources;
	}

	public List<ExecutionTracker.Snapshot> history(String jobId) {
		for (JobHistorySource source : this.sources) {
			if (source.supports(jobId)) {
				List<ExecutionTracker.Snapshot> records = source.history(jobId);
				if (!records.isEmpty()) {
					return records;
				}
			}
		}
		return this.tracker.history(jobId);
	}

}
