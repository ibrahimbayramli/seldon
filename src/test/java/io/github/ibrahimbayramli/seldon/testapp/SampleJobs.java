package io.github.ibrahimbayramli.seldon.testapp;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SampleJobs {

	private final AtomicInteger pings = new AtomicInteger();
	private final AtomicInteger failures = new AtomicInteger();

	@Scheduled(cron = "0 0 3 * * *")
	public void nightly() {
		// Intentionally empty; used for discovery.
	}

	@Scheduled(fixedDelay = 3_600_000, initialDelay = 3_600_000)
	public void ping() {
		this.pings.incrementAndGet();
	}

	@Scheduled(fixedDelay = 3_600_000, initialDelay = 3_600_000)
	public void slow() throws InterruptedException {
		Thread.sleep(2_000);
	}

	@Scheduled(fixedRate = 3_600_000, initialDelay = 3_600_000)
	public void flaky() {
		this.failures.incrementAndGet();
		throw new IllegalStateException("sample failure");
	}

	public int pingCount() {
		return this.pings.get();
	}

	public int failureCount() {
		return this.failures.get();
	}

}
