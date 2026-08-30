package io.github.ibrahimbayramli.seldon.web;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import io.github.ibrahimbayramli.seldon.SeldonProperties;
import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.JobCatalog;
import io.github.ibrahimbayramli.seldon.job.JobControlService;
import io.github.ibrahimbayramli.seldon.job.JobHistoryService;
import io.github.ibrahimbayramli.seldon.job.JobOutcome;
import io.github.ibrahimbayramli.seldon.job.JobStatsService;
import io.github.ibrahimbayramli.seldon.job.JobTriggerService;
import io.github.ibrahimbayramli.seldon.job.JobView;
import io.github.ibrahimbayramli.seldon.job.NoSuchJobException;

@Controller
@RequestMapping("${seldon.path:/seldon}")
public class SeldonController {

	static final String INDEX_VIEW = "seldon/index";
	static final String DETAIL_VIEW = "seldon/detail";
	static final String OVERVIEW_VIEW = "seldon/overview";
	static final String GROUPS_VIEW = "seldon/groups";

	private final SeldonProperties properties;
	private final JobCatalog catalog;
	private final JobTriggerService triggers;
	private final JobControlService controls;
	private final JobHistoryService history;
	private final JobStatsService stats;
	private final SeldonMessages messages;
	private final Environment environment;

	public SeldonController(
			SeldonProperties properties,
			JobCatalog catalog,
			JobTriggerService triggers,
			JobControlService controls,
			JobHistoryService history,
			JobStatsService stats,
			SeldonMessages messages,
			Environment environment) {
		this.properties = properties;
		this.catalog = catalog;
		this.triggers = triggers;
		this.controls = controls;
		this.history = history;
		this.stats = stats;
		this.messages = messages;
		this.environment = environment;
	}

	@ModelAttribute("basePath")
	public String basePath() {
		return this.properties.getPath();
	}

	@ModelAttribute("tagline")
	public String tagline(Locale locale) {
		String name = this.properties.applicationLabel(this.environment.getProperty("spring.application.name"));
		if (name.isEmpty()) {
			return this.messages.get("seldon.tagline.fallback", locale);
		}
		return this.messages.get("seldon.tagline", locale, name);
	}

	@GetMapping
	public String index(@RequestParam(value = "q", required = false) String query, Model model) {
		List<JobView> all = this.catalog.list();
		List<JobView> jobs = this.catalog.list(query);
		model.addAttribute("jobs", jobs);
		model.addAttribute("jobCount", jobs.size());
		model.addAttribute("totalCount", all.size());
		model.addAttribute("query", query == null ? "" : query);
		model.addAttribute("stats", this.stats.snapshot(all));
		return INDEX_VIEW;
	}

	@GetMapping("/overview")
	public String overview(
			@RequestParam(value = "status", required = false) String status,
			@RequestParam(value = "kind", required = false) String kind,
			Model model) {
		if (!blank(status).isEmpty() || !blank(kind).isEmpty()) {
			return "redirect:" + groupsUrl(status, kind);
		}
		model.addAttribute("stats", this.stats.snapshot());
		return OVERVIEW_VIEW;
	}

	@GetMapping("/groups")
	public String groups(
			@RequestParam(value = "status", required = false) String status,
			@RequestParam(value = "kind", required = false) String kind,
			Model model,
			Locale locale) {
		String statusFilter = blank(status);
		String kindFilter = blank(kind);
		if (statusFilter.isEmpty() && kindFilter.isEmpty()) {
			return "redirect:" + this.properties.getPath() + "/overview";
		}
		List<JobView> jobs = this.catalog.list(null, statusFilter, kindFilter);
		model.addAttribute("stats", this.stats.snapshot());
		model.addAttribute("jobs", jobs);
		model.addAttribute("jobCount", jobs.size());
		model.addAttribute("status", statusFilter);
		model.addAttribute("kind", kindFilter);
		model.addAttribute("groupTitle", this.messages.get(groupKey(statusFilter, kindFilter), locale));
		return GROUPS_VIEW;
	}

	@GetMapping("/locale")
	public String locale(
			@RequestParam("lang") String lang,
			HttpServletRequest request,
			HttpServletResponse response) {
		Locale locale = SeldonLocaleInterceptor.parse(lang);
		if (locale != null) {
			SeldonLocaleInterceptor.writeCookie(response, locale, this.properties.getPath());
		}
		return "redirect:" + safeReturn(request);
	}

	@GetMapping("/jobs/{id:.+}")
	public String detail(@PathVariable("id") String id, Model model) {
		JobView job = this.catalog.require(id);
		List<ExecutionTracker.Snapshot> records = this.history.history(id);
		int succeeded = 0;
		int failed = 0;
		for (ExecutionTracker.Snapshot record : records) {
			if (record.outcome() == JobOutcome.SUCCESS) {
				succeeded++;
			}
			else if (record.outcome() == JobOutcome.FAILED) {
				failed++;
			}
		}
		int recorded = succeeded + failed;
		model.addAttribute("job", job);
		model.addAttribute("history", records);
		model.addAttribute("historySucceeded", succeeded);
		model.addAttribute("historyFailed", failed);
		model.addAttribute("historySucceededPercent", recorded == 0 ? 0 : Math.round(succeeded * 100.0 / recorded));
		model.addAttribute("historyFailedPercent", recorded == 0 ? 0 : Math.round(failed * 100.0 / recorded));
		return DETAIL_VIEW;
	}

	@PostMapping("/jobs/{id:.+}/run")
	public String run(
			@PathVariable("id") String id,
			@RequestParam(value = "q", required = false) String query,
			@RequestParam(value = "from", required = false) String from,
			@RequestParam(value = "status", required = false) String status,
			@RequestParam(value = "kind", required = false) String kind,
			RedirectAttributes redirectAttributes,
			Locale locale) {
		return act(id, query, from, status, kind, redirectAttributes, locale, "seldon.trigger.ok", "seldon.trigger.error",
				() -> this.triggers.trigger(id));
	}

	@PostMapping("/jobs/{id:.+}/pause")
	public String pause(
			@PathVariable("id") String id,
			@RequestParam(value = "q", required = false) String query,
			@RequestParam(value = "from", required = false) String from,
			@RequestParam(value = "status", required = false) String status,
			@RequestParam(value = "kind", required = false) String kind,
			RedirectAttributes redirectAttributes,
			Locale locale) {
		return act(id, query, from, status, kind, redirectAttributes, locale, "seldon.pause.ok", "seldon.pause.error",
				() -> this.controls.pause(id));
	}

	@PostMapping("/jobs/{id:.+}/resume")
	public String resume(
			@PathVariable("id") String id,
			@RequestParam(value = "q", required = false) String query,
			@RequestParam(value = "from", required = false) String from,
			@RequestParam(value = "status", required = false) String status,
			@RequestParam(value = "kind", required = false) String kind,
			RedirectAttributes redirectAttributes,
			Locale locale) {
		return act(id, query, from, status, kind, redirectAttributes, locale, "seldon.resume.ok", "seldon.resume.error",
				() -> this.controls.resume(id));
	}

	private String act(
			String id,
			String query,
			String from,
			String status,
			String kind,
			RedirectAttributes redirectAttributes,
			Locale locale,
			String okKey,
			String errorKey,
			Action action) {
		String name = id;
		try {
			name = this.catalog.require(id).name();
			action.run();
			redirectAttributes.addFlashAttribute("notice", this.messages.get(okKey, locale, name));
		}
		catch (NoSuchJobException ex) {
			redirectAttributes.addFlashAttribute("alert", this.messages.get("seldon.trigger.missing", locale, id));
		}
		catch (Exception ex) {
			String detail = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
			redirectAttributes.addFlashAttribute("alert", this.messages.get(errorKey, locale, name, detail));
		}
		if ("detail".equals(from)) {
			return "redirect:" + this.properties.getPath() + "/jobs/" + url(id);
		}
		if ("groups".equals(from) || "overview".equals(from)) {
			return "redirect:" + groupsUrl(status, kind);
		}
		if (query == null || query.isBlank()) {
			return "redirect:" + this.properties.getPath();
		}
		return "redirect:" + this.properties.getPath() + "?q=" + url(query);
	}

	private String groupsUrl(String status, String kind) {
		StringBuilder path = new StringBuilder(this.properties.getPath()).append("/groups");
		boolean first = true;
		if (status != null && !status.isBlank()) {
			path.append(first ? '?' : '&').append("status=").append(url(status));
			first = false;
		}
		if (kind != null && !kind.isBlank()) {
			path.append(first ? '?' : '&').append("kind=").append(url(kind));
		}
		return path.toString();
	}

	private static String groupKey(String status, String kind) {
		return switch (status) {
			case "success" -> "seldon.dash.group.success";
			case "failed" -> "seldon.dash.group.failed";
			case "running" -> "seldon.dash.group.running";
			case "never" -> "seldon.dash.group.never";
			case "paused" -> "seldon.dash.group.paused";
			default -> switch (kind) {
				case "scheduled" -> "seldon.dash.group.scheduled";
				case "quartz" -> "seldon.dash.group.quartz";
				case "batch" -> "seldon.dash.group.batch";
				default -> "seldon.dash.group.all";
			};
		};
	}

	private String safeReturn(HttpServletRequest request) {
		String base = this.properties.getPath();
		String referer = request.getHeader("Referer");
		if (referer == null || referer.isBlank()) {
			return base;
		}
		try {
			String path = URI.create(referer).getPath();
			if (path == null || !path.startsWith("/") || path.startsWith("//")) {
				return base;
			}
			if (path.equals(base + "/locale")) {
				return base;
			}
			if (path.equals(base) || path.startsWith(base + "/")) {
				String query = URI.create(referer).getRawQuery();
				return query == null || query.isBlank() ? path : path + "?" + query;
			}
		}
		catch (IllegalArgumentException ex) {
			return base;
		}
		return base;
	}

	private static String blank(String value) {
		return value == null ? "" : value.trim();
	}

	private static String url(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}

	@ExceptionHandler(NoSuchJobException.class)
	public String missing(NoSuchJobException ex, RedirectAttributes redirectAttributes, Locale locale) {
		redirectAttributes.addFlashAttribute("alert",
				this.messages.get("seldon.trigger.missing", locale, ex.getJobId()));
		return "redirect:" + this.properties.getPath();
	}

	@FunctionalInterface
	private interface Action {
		void run() throws Exception;
	}

}
