package io.github.ibrahimbayramli.seldon.job;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.ObjectProvider;

/**
 * Combined view of every job Seldon can see in the host application.
 */
public class JobCatalog {

	private final ObjectProvider<JobSource> sources;

	public JobCatalog(ObjectProvider<JobSource> sources) {
		this.sources = sources;
	}

	public List<JobView> list() {
		return this.sources.orderedStream()
				.flatMap(source -> source.list().stream())
				.sorted(Comparator.comparing(JobView::name, String.CASE_INSENSITIVE_ORDER)
						.thenComparing(JobView::id))
				.toList();
	}

	public List<JobView> list(String query) {
		List<JobView> jobs = list();
		if (query == null || query.isBlank()) {
			return jobs;
		}
		String needle = query.trim().toLowerCase(Locale.ROOT);
		return jobs.stream().filter(job -> job.searchText().contains(needle)).toList();
	}

	public List<JobView> list(String query, String status, String kind) {
		return list(query).stream()
				.filter(job -> matchesStatus(job, status))
				.filter(job -> matchesKind(job, kind))
				.toList();
	}

	public JobView require(String jobId) {
		return list().stream()
				.filter(job -> job.id().equals(jobId))
				.findFirst()
				.orElseThrow(() -> new NoSuchJobException(jobId));
	}

	static boolean matchesStatus(JobView job, String status) {
		if (status == null || status.isBlank() || "all".equalsIgnoreCase(status)) {
			return true;
		}
		return switch (status.trim().toLowerCase(Locale.ROOT)) {
			case "success", "succeeded", "ok" -> job.outcome() == JobOutcome.SUCCESS;
			case "failed", "fail" -> job.failed();
			case "running" -> job.running();
			case "never", "none" -> job.outcome() == JobOutcome.NONE;
			case "paused" -> job.paused();
			default -> true;
		};
	}

	static boolean matchesKind(JobView job, String kind) {
		if (kind == null || kind.isBlank()) {
			return true;
		}
		return job.kindKey().equals(kind.trim().toLowerCase(Locale.ROOT));
	}

}
