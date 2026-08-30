package io.github.ibrahimbayramli.seldon.testapp;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class BatchJobs {

	@Bean
	public Job purgeJob(JobRepository jobRepository, PlatformTransactionManager transactionManager) {
		return new JobBuilder("purge", jobRepository)
				.start(new StepBuilder("purgeStep", jobRepository)
						.tasklet((contribution, chunkContext) -> RepeatStatus.FINISHED, transactionManager)
						.build())
				.build();
	}

}
