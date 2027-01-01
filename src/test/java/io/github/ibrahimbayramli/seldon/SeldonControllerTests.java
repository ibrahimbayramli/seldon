package io.github.ibrahimbayramli.seldon;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.servlet.http.Cookie;

import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.JobCatalog;
import io.github.ibrahimbayramli.seldon.job.JobView;
import io.github.ibrahimbayramli.seldon.testapp.SeldonTestApplication;

@SpringBootTest(classes = SeldonTestApplication.class)
@AutoConfigureMockMvc
class SeldonControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JobCatalog catalog;

	@Autowired
	private ExecutionTracker tracker;

	@Test
	void listsJobsInEnglishByDefaultHeader() throws Exception {
		this.mockMvc.perform(get("/seldon").header("Accept-Language", "en"))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Seldon")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Seldon Test active jobs")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("SampleJobs.ping")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("inventory")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("purge")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Run now")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Duration")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString(">EN</a>")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString(">TR</a>")));
	}

	@Test
	void listsJobsInTurkishWhenRequested() throws Exception {
		this.mockMvc.perform(get("/seldon").header("Accept-Language", "tr"))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Seldon Test aktif Joblar")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Şimdi çalıştır")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Job")));
	}

	@Test
	void languageCookieOverridesAcceptLanguage() throws Exception {
		this.mockMvc.perform(get("/seldon")
						.header("Accept-Language", "en")
						.cookie(new Cookie("seldon-lang", "tr")))
				.andExpect(status().isOk())
				.andExpect(content().string(Matchers.containsString("Şimdi çalıştır")))
				.andExpect(content().string(Matchers.containsString("aktif Joblar")));
	}

	@Test
	void localeEndpointSetsLanguageCookie() throws Exception {
		this.mockMvc.perform(get("/seldon/locale")
						.param("lang", "tr")
						.header("Referer", "http://localhost/seldon"))
				.andExpect(status().isFound())
				.andExpect(redirectedUrl("/seldon"))
				.andExpect(cookie().value("seldon-lang", "tr"));
	}

	@Test
	void servesStylesheet() throws Exception {
		this.mockMvc.perform(get("/seldon/assets/seldon.css"))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("--paper")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("@media (prefers-color-scheme: dark)")));
	}

	@Test
	void searchFiltersList() throws Exception {
		this.mockMvc.perform(get("/seldon").param("q", "inventory").header("Accept-Language", "en"))
				.andExpect(status().isOk())
				.andExpect(content().string(Matchers.containsString("inventory")))
				.andExpect(content().string(Matchers.not(Matchers.containsString("SampleJobs.nightly"))));
	}

	@Test
	void jobDetailShowsHistoryHeading() throws Exception {
		JobView ping = job("SampleJobs.ping");
		this.mockMvc.perform(get("/seldon/jobs/{id}", ping.id()).header("Accept-Language", "en"))
				.andExpect(status().isOk())
				.andExpect(content().string(Matchers.containsString("Recent runs")));
	}

	@Test
	void listOmitsErrorMessageThatDetailShows() throws Exception {
		JobView flaky = job("SampleJobs.flaky");
		this.tracker.failed(flaky.id(), new IllegalStateException("sample failure"));
		try {
			this.mockMvc.perform(get("/seldon").header("Accept-Language", "en"))
					.andExpect(status().isOk())
					.andExpect(content().string(Matchers.containsString("FAILED")))
					.andExpect(content().string(Matchers.not(Matchers.containsString("sample failure"))));
			this.mockMvc.perform(get("/seldon/jobs/{id}", flaky.id()).header("Accept-Language", "en"))
					.andExpect(status().isOk())
					.andExpect(content().string(Matchers.containsString("sample failure")));
		}
		finally {
			this.tracker.succeeded(flaky.id());
		}
	}

	@Test
	void jsonApiListsJobs() throws Exception {
		this.mockMvc.perform(get("/seldon/api/jobs").accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.jobs[*].name", Matchers.hasItems("SampleJobs.ping", "inventory", "purge")))
				.andExpect(jsonPath("$.stats.total").isNumber())
				.andExpect(jsonPath("$.stats.never").isNumber());
	}

	@Test
	void jsonApiExposesStats() throws Exception {
		this.mockMvc.perform(get("/seldon/api/stats").accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.total").isNumber())
				.andExpect(jsonPath("$.succeeded").isNumber())
				.andExpect(jsonPath("$.failed").isNumber())
				.andExpect(jsonPath("$.running").isNumber());
	}

	@Test
	void dashboardShowsCharts() throws Exception {
		this.mockMvc.perform(get("/seldon/overview").header("Accept-Language", "en"))
				.andExpect(status().isOk())
				.andExpect(content().string(Matchers.containsString("Overview")))
				.andExpect(content().string(Matchers.containsString("Last run")))
				.andExpect(content().string(Matchers.containsString("id=\"history-chart\"")))
				.andExpect(content().string(Matchers.containsString("Source")))
				.andExpect(content().string(Matchers.containsString("seldon-dash")))
				.andExpect(content().string(Matchers.containsString("seldon-ratio")))
				.andExpect(content().string(Matchers.containsString("id=\"history-filter\"")))
				.andExpect(content().string(Matchers.containsString("data-page=\"overview\"")))
				.andExpect(content().string(Matchers.not(Matchers.containsString("id=\"jobs-table\""))));
	}

	@Test
	void overviewFilterOpensASeparatePage() throws Exception {
		JobView flaky = job("SampleJobs.flaky");
		this.tracker.failed(flaky.id(), new IllegalStateException("sample failure"));
		try {
			this.mockMvc.perform(get("/seldon/overview").param("status", "failed"))
					.andExpect(status().is3xxRedirection())
					.andExpect(redirectedUrl("/seldon/groups?status=failed"));
			this.mockMvc.perform(get("/seldon/groups").param("status", "failed").header("Accept-Language", "en"))
					.andExpect(status().isOk())
					.andExpect(content().string(Matchers.containsString("Failed")))
					.andExpect(content().string(Matchers.containsString("SampleJobs.flaky")))
					.andExpect(content().string(Matchers.containsString("id=\"jobs-table\"")))
					.andExpect(content().string(Matchers.containsString("back-btn")))
					.andExpect(content().string(Matchers.containsString("Back to overview")))
					.andExpect(content().string(Matchers.not(Matchers.containsString("SampleJobs.nightly"))));
		}
		finally {
			this.tracker.succeeded(flaky.id());
		}
	}

	@Test
	void jobListDoesNotEmbedOverview() throws Exception {
		this.mockMvc.perform(get("/seldon").header("Accept-Language", "en"))
				.andExpect(status().isOk())
				.andExpect(content().string(Matchers.containsString("Overview")))
				.andExpect(content().string(Matchers.not(Matchers.containsString("seldon-ratio"))));
	}

	@Test
	void runningJobIsMarkedInTheList() throws Exception {
		JobView ping = job("SampleJobs.ping");
		this.tracker.started(ping.id());
		try {
			this.mockMvc.perform(get("/seldon").header("Accept-Language", "en"))
					.andExpect(status().isOk())
					.andExpect(content().string(Matchers.containsString("is-running")))
					.andExpect(content().string(Matchers.containsString("In progress")))
					.andExpect(content().string(Matchers.containsString("live-flag")));
		}
		finally {
			this.tracker.succeeded(ping.id());
		}
	}

	@Test
	void jsonApiPauseResumeAndHistory() throws Exception {
		JobView ping = job("SampleJobs.ping");
		this.mockMvc.perform(post("/seldon/api/jobs/{id}/run", ping.id()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.job.outcome").value("SUCCESS"));
		this.mockMvc.perform(get("/seldon/api/jobs/{id}/history", ping.id()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.history").isArray())
				.andExpect(jsonPath("$.history[0].outcome").value("SUCCESS"));
		this.mockMvc.perform(post("/seldon/api/jobs/{id}/pause", ping.id()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paused").value(true))
				.andExpect(jsonPath("$.nextRunAt").value(org.hamcrest.Matchers.nullValue()));
		this.mockMvc.perform(post("/seldon/api/jobs/{id}/resume", ping.id()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paused").value(false))
				.andExpect(jsonPath("$.nextRunAt").isNotEmpty());
	}

	@Test
	void jsonApiUnknownJobIsNotFound() throws Exception {
		this.mockMvc.perform(get("/seldon/api/jobs/scheduled:does.not.exist"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").exists());
	}

	@Test
	void triggeringFromUiRedirects() throws Exception {
		JobView ping = this.catalog.list().stream()
				.filter(job -> "SampleJobs.ping".equals(job.name()))
				.findFirst()
				.orElseThrow();
		this.mockMvc.perform(post("/seldon/jobs/{id}/run", ping.id()).header("Accept-Language", "en"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/seldon"))
				.andExpect(flash().attribute("notice", org.hamcrest.Matchers.containsString("Triggered")));
	}

	private JobView job(String name) {
		return this.catalog.list().stream()
				.filter(candidate -> name.equals(candidate.name()))
				.findFirst()
				.orElseThrow();
	}

}
