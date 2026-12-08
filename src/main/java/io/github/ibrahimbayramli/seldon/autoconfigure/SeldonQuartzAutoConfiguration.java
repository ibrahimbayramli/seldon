package io.github.ibrahimbayramli.seldon.autoconfigure;

import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;

import io.github.ibrahimbayramli.seldon.discovery.QuartzJobController;
import io.github.ibrahimbayramli.seldon.discovery.QuartzJobRunner;
import io.github.ibrahimbayramli.seldon.discovery.QuartzJobSource;
import io.github.ibrahimbayramli.seldon.discovery.SeldonQuartzJobListener;
import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;

/**
 * Quartz integration, loaded only when a {@link Scheduler} is already on the classpath.
 */
@AutoConfiguration(
		after = SeldonAutoConfiguration.class,
		afterName = "org.springframework.boot.autoconfigure.quartz.QuartzAutoConfiguration")
@ConditionalOnClass(Scheduler.class)
@ConditionalOnBean({ Scheduler.class, ExecutionTracker.class })
@ConditionalOnBooleanProperty(prefix = "seldon", name = "enabled", matchIfMissing = true)
public class SeldonQuartzAutoConfiguration {

	@Bean
	public QuartzJobSource seldonQuartzJobSource(Scheduler scheduler, ExecutionTracker tracker) {
		return new QuartzJobSource(scheduler, tracker);
	}

	@Bean
	public QuartzJobRunner seldonQuartzJobRunner(Scheduler scheduler, ExecutionTracker tracker) {
		return new QuartzJobRunner(scheduler, tracker);
	}

	@Bean
	public QuartzJobController seldonQuartzJobController(Scheduler scheduler) {
		return new QuartzJobController(scheduler);
	}

	@Bean
	public SeldonQuartzJobListener seldonQuartzJobListener(Scheduler scheduler, ExecutionTracker tracker)
			throws SchedulerException {
		SeldonQuartzJobListener listener = new SeldonQuartzJobListener(tracker);
		scheduler.getListenerManager().addJobListener(listener);
		return listener;
	}

}
