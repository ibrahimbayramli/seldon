package io.github.ibrahimbayramli.seldon.testapp;

import java.util.concurrent.atomic.AtomicInteger;

import org.quartz.Job;
import org.quartz.JobExecutionContext;

public class InventoryJob implements Job {

	static final AtomicInteger RUNS = new AtomicInteger();

	@Override
	public void execute(JobExecutionContext context) {
		RUNS.incrementAndGet();
	}

	public static int runCount() {
		return RUNS.get();
	}

	public static void reset() {
		RUNS.set(0);
	}

}
