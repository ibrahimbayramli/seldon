package io.github.ibrahimbayramli.seldon.job;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-process pause flags for job types that have no native pause API.
 */
public class PauseRegistry {

	private final Set<String> paused = ConcurrentHashMap.newKeySet();

	public boolean isPaused(String jobId) {
		return jobId != null && this.paused.contains(jobId);
	}

	public void pause(String jobId) {
		this.paused.add(jobId);
	}

	public void resume(String jobId) {
		this.paused.remove(jobId);
	}

}
