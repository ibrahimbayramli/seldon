package io.github.ibrahimbayramli.seldon.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.JobCatalog;
import io.github.ibrahimbayramli.seldon.job.JobControlService;
import io.github.ibrahimbayramli.seldon.job.JobHistoryService;
import io.github.ibrahimbayramli.seldon.job.JobStats;
import io.github.ibrahimbayramli.seldon.job.JobStatsService;
import io.github.ibrahimbayramli.seldon.job.JobTriggerService;
import io.github.ibrahimbayramli.seldon.job.JobView;
import io.github.ibrahimbayramli.seldon.job.NoSuchJobException;

@RestController
@RequestMapping("${seldon.path:/seldon}/api")
public class SeldonApiController {

	private final JobCatalog catalog;
	private final JobTriggerService triggers;
	private final JobControlService controls;
	private final JobHistoryService history;
	private final JobStatsService stats;

	public SeldonApiController(
			JobCatalog catalog,
			JobTriggerService triggers,
			JobControlService controls,
			JobHistoryService history,
			JobStatsService stats) {
		this.catalog = catalog;
		this.triggers = triggers;
		this.controls = controls;
		this.history = history;
		this.stats = stats;
	}

	@GetMapping("/jobs")
	public JobListResponse list(
			@RequestParam(value = "q", required = false) String query,
			@RequestParam(value = "status", required = false) String status,
			@RequestParam(value = "kind", required = false) String kind) {
		List<JobView> jobs = this.catalog.list(query, status, kind);
		return new JobListResponse(jobs, jobs.size(), query, this.stats.snapshot());
	}

	@GetMapping("/stats")
	public JobStats stats() {
		return this.stats.snapshot();
	}

	@GetMapping("/jobs/{id:.+}")
	public JobDetailResponse one(@PathVariable("id") String id) {
		return new JobDetailResponse(this.catalog.require(id), this.history.history(id));
	}

	@GetMapping("/jobs/{id:.+}/history")
	public HistoryResponse history(@PathVariable("id") String id) {
		this.catalog.require(id);
		return new HistoryResponse(id, this.history.history(id));
	}

	@PostMapping("/jobs/{id:.+}/run")
	public JobDetailResponse run(@PathVariable("id") String id) throws Exception {
		this.catalog.require(id);
		this.triggers.trigger(id);
		return new JobDetailResponse(this.catalog.require(id), this.history.history(id));
	}

	@PostMapping("/jobs/{id:.+}/pause")
	public JobView pause(@PathVariable("id") String id) throws Exception {
		this.catalog.require(id);
		this.controls.pause(id);
		return this.catalog.require(id);
	}

	@PostMapping("/jobs/{id:.+}/resume")
	public JobView resume(@PathVariable("id") String id) throws Exception {
		this.catalog.require(id);
		this.controls.resume(id);
		return this.catalog.require(id);
	}

	@ExceptionHandler(NoSuchJobException.class)
	public ResponseEntity<ErrorResponse> missing(NoSuchJobException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(ex.getMessage()));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> failed(Exception ex) {
		String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ErrorResponse(message));
	}

	public record JobListResponse(List<JobView> jobs, int count, String query, JobStats stats) {
	}

	public record JobDetailResponse(JobView job, List<ExecutionTracker.Snapshot> history) {
	}

	public record HistoryResponse(String jobId, List<ExecutionTracker.Snapshot> history) {
	}

	public record ErrorResponse(String error) {
	}

}
