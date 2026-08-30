package io.github.ibrahimbayramli.seldon.job;

import org.springframework.util.ClassUtils;

/**
 * Stable identifiers used in the UI and trigger endpoints.
 */
public final class JobIds {

	public static final String SCHEDULED_PREFIX = "scheduled:";
	public static final String QUARTZ_PREFIX = "quartz:";
	public static final String BATCH_PREFIX = "batch:";

	private JobIds() {
	}

	public static String scheduled(Class<?> type, String methodName) {
		return SCHEDULED_PREFIX + ClassUtils.getUserClass(type).getName() + "." + methodName;
	}

	public static String quartz(String group, String name) {
		return QUARTZ_PREFIX + group + "." + name;
	}

	public static String batch(String jobName) {
		return BATCH_PREFIX + jobName;
	}

	public static boolean scheduled(String jobId) {
		return jobId != null && jobId.startsWith(SCHEDULED_PREFIX);
	}

	public static boolean quartz(String jobId) {
		return jobId != null && jobId.startsWith(QUARTZ_PREFIX);
	}

	public static boolean isBatch(String jobId) {
		return jobId != null && jobId.startsWith(BATCH_PREFIX);
	}

	public static String batchName(String jobId) {
		if (!isBatch(jobId)) {
			throw new IllegalArgumentException(jobId);
		}
		return jobId.substring(BATCH_PREFIX.length());
	}

}
