package io.github.ibrahimbayramli.seldon.autoconfigure;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;

import io.github.ibrahimbayramli.seldon.SeldonProperties;
import io.github.ibrahimbayramli.seldon.discovery.BatchJobRunner;
import io.github.ibrahimbayramli.seldon.discovery.BatchJobSource;
import io.github.ibrahimbayramli.seldon.job.BatchJobController;
import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.PauseRegistry;

/**
 * Spring Batch integration, loaded only when Batch jobs are already in the host application.
 */
@AutoConfiguration(
		after = SeldonAutoConfiguration.class,
		afterName = "org.springframework.boot.batch.autoconfigure.BatchAutoConfiguration")
@ConditionalOnClass(Job.class)
@ConditionalOnBean({ Job.class, ExecutionTracker.class })
@ConditionalOnBooleanProperty(prefix = "seldon", name = "enabled", matchIfMissing = true)
public class SeldonBatchAutoConfiguration {

	@Bean
	public BatchJobSource seldonBatchJobSource(
			ObjectProvider<Job> jobs,
			ObjectProvider<JobRepository> repositories,
			ExecutionTracker tracker,
			PauseRegistry pauses,
			SeldonProperties properties) {
		return new BatchJobSource(jobs, repositories, tracker, pauses, properties);
	}

	@Bean
	public BatchJobRunner seldonBatchJobRunner(
			ObjectProvider<Job> jobs,
			ObjectProvider<JobOperator> operators,
			ExecutionTracker tracker) {
		return new BatchJobRunner(jobs, operators, tracker);
	}

	@Bean
	public BatchJobController seldonBatchJobController(PauseRegistry pauses) {
		return new BatchJobController(pauses);
	}

}
