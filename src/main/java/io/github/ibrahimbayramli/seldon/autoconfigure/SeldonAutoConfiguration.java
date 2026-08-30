package io.github.ibrahimbayramli.seldon.autoconfigure;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication.Type;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.config.ScheduledTaskHolder;

import io.github.ibrahimbayramli.seldon.SeldonProperties;
import io.github.ibrahimbayramli.seldon.discovery.ScheduledJobRunner;
import io.github.ibrahimbayramli.seldon.discovery.ScheduledJobSource;
import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.JobCatalog;
import io.github.ibrahimbayramli.seldon.job.JobControlService;
import io.github.ibrahimbayramli.seldon.job.JobController;
import io.github.ibrahimbayramli.seldon.job.JobHistoryService;
import io.github.ibrahimbayramli.seldon.job.JobHistorySource;
import io.github.ibrahimbayramli.seldon.job.JobRunner;
import io.github.ibrahimbayramli.seldon.job.JobSource;
import io.github.ibrahimbayramli.seldon.job.JobStatsService;
import io.github.ibrahimbayramli.seldon.job.JobTriggerService;
import io.github.ibrahimbayramli.seldon.job.PauseRegistry;
import io.github.ibrahimbayramli.seldon.job.ScheduledJobController;
import io.github.ibrahimbayramli.seldon.web.SeldonWebConfiguration;

/**
 * Registers Seldon when the host is a servlet web application.
 */
@AutoConfiguration(beforeName = "org.springframework.boot.autoconfigure.task.TaskSchedulingAutoConfiguration")
@ConditionalOnWebApplication(type = Type.SERVLET)
@ConditionalOnBooleanProperty(prefix = "seldon", name = "enabled", matchIfMissing = true)
@EnableConfigurationProperties(SeldonProperties.class)
@Import(SeldonWebConfiguration.class)
public class SeldonAutoConfiguration {

	@Bean
	public static SeldonTaskSchedulerPostProcessor seldonTaskSchedulerPostProcessor() {
		return new SeldonTaskSchedulerPostProcessor();
	}

	@Bean
	public static SeldonLocaleResolverPostProcessor seldonLocaleResolverPostProcessor() {
		return new SeldonLocaleResolverPostProcessor();
	}

	@Bean
	public PauseRegistry seldonPauseRegistry() {
		return new PauseRegistry();
	}

	@Bean
	public ExecutionTracker seldonExecutionTracker(SeldonProperties properties) {
		return new ExecutionTracker(properties.getHistorySize());
	}

	@Bean
	public ScheduledJobSource seldonScheduledJobSource(
			ObjectProvider<ScheduledTaskHolder> holders,
			ExecutionTracker tracker,
			PauseRegistry pauses) {
		return new ScheduledJobSource(holders, tracker, pauses);
	}

	@Bean
	public ScheduledJobRunner seldonScheduledJobRunner(
			ObjectProvider<ScheduledTaskHolder> holders,
			ExecutionTracker tracker) {
		return new ScheduledJobRunner(holders, tracker);
	}

	@Bean
	public ScheduledJobController seldonScheduledJobController(PauseRegistry pauses) {
		return new ScheduledJobController(pauses);
	}

	@Bean
	public JobCatalog seldonJobCatalog(ObjectProvider<JobSource> sources) {
		return new JobCatalog(sources);
	}

	@Bean
	public JobTriggerService seldonJobTriggerService(ObjectProvider<JobRunner> runners) {
		return new JobTriggerService(runners);
	}

	@Bean
	public JobControlService seldonJobControlService(ObjectProvider<JobController> controllers) {
		return new JobControlService(controllers);
	}

	@Bean
	public JobHistoryService seldonJobHistoryService(
			ExecutionTracker tracker,
			ObjectProvider<JobHistorySource> historySources) {
		return new JobHistoryService(tracker, historySources);
	}

	@Bean
	public JobStatsService seldonJobStatsService(JobCatalog catalog, JobHistoryService history) {
		return new JobStatsService(catalog, history);
	}

}
