package io.github.ibrahimbayramli.seldon.discovery;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ScheduledFuture;

import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.Trigger;

import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.PauseRegistry;

/**
 * Records runs and honours pause for Spring scheduled tasks.
 */
public final class SeldonTaskScheduler implements TaskScheduler {

	private final TaskScheduler delegate;
	private final ExecutionTracker tracker;
	private final PauseRegistry pauses;

	public SeldonTaskScheduler(TaskScheduler delegate, ExecutionTracker tracker, PauseRegistry pauses) {
		this.delegate = delegate;
		this.tracker = tracker;
		this.pauses = pauses;
	}

	@Override
	public Clock getClock() {
		return this.delegate.getClock();
	}

	@Override
	public ScheduledFuture<?> schedule(Runnable task, Trigger trigger) {
		return this.delegate.schedule(wrap(task), trigger);
	}

	@Override
	public ScheduledFuture<?> schedule(Runnable task, Instant startTime) {
		return this.delegate.schedule(wrap(task), startTime);
	}

	@Override
	public ScheduledFuture<?> scheduleAtFixedRate(Runnable task, Instant startTime, Duration period) {
		return this.delegate.scheduleAtFixedRate(wrap(task), startTime, period);
	}

	@Override
	public ScheduledFuture<?> scheduleAtFixedRate(Runnable task, Duration period) {
		return this.delegate.scheduleAtFixedRate(wrap(task), period);
	}

	@Override
	public ScheduledFuture<?> scheduleWithFixedDelay(Runnable task, Instant startTime, Duration delay) {
		return this.delegate.scheduleWithFixedDelay(wrap(task), startTime, delay);
	}

	@Override
	public ScheduledFuture<?> scheduleWithFixedDelay(Runnable task, Duration delay) {
		return this.delegate.scheduleWithFixedDelay(wrap(task), delay);
	}

	private Runnable wrap(Runnable task) {
		return () -> {
			String jobId = ScheduledTasks.id(task);
			if (this.pauses.isPaused(jobId)) {
				return;
			}
			this.tracker.started(jobId);
			try {
				task.run();
				this.tracker.succeeded(jobId);
			}
			catch (RuntimeException | Error error) {
				this.tracker.failed(jobId, error);
				throw error;
			}
		};
	}

}
