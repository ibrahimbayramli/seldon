package io.github.ibrahimbayramli.seldon.testapp;

import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.quartz.CronScheduleBuilder;

@Configuration
public class QuartzJobs {

	@Bean
	public JobDetail inventoryJobDetail() {
		return JobBuilder.newJob(InventoryJob.class)
				.withIdentity("inventory", "ops")
				.storeDurably()
				.build();
	}

	@Bean
	public Trigger inventoryTrigger(JobDetail inventoryJobDetail) {
		return TriggerBuilder.newTrigger()
				.forJob(inventoryJobDetail)
				.withIdentity("inventoryCron", "ops")
				.withSchedule(CronScheduleBuilder.cronSchedule("0 0 5 * * ?"))
				.build();
	}

}
