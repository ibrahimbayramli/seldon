package io.github.ibrahimbayramli.seldon.discovery;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Duration;

import org.springframework.scheduling.config.CronTask;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.scheduling.config.FixedRateTask;
import org.springframework.scheduling.config.OneTimeTask;
import org.springframework.scheduling.config.Task;
import org.springframework.scheduling.support.ScheduledMethodRunnable;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;

import io.github.ibrahimbayramli.seldon.job.JobIds;

final class ScheduledTasks {

	private ScheduledTasks() {
	}

	static ScheduledMethodRunnable methodRunnable(Runnable runnable) {
		Runnable current = runnable;
		for (int i = 0; i < 8 && current != null; i++) {
			if (current instanceof ScheduledMethodRunnable methodRunnable) {
				return methodRunnable;
			}
			current = unwrap(current);
		}
		return null;
	}

	static String id(Task task) {
		return id(task.getRunnable());
	}

	static String id(Runnable runnable) {
		ScheduledMethodRunnable methodRunnable = methodRunnable(runnable);
		if (methodRunnable != null) {
			return JobIds.scheduled(methodRunnable.getTarget().getClass(), methodRunnable.getMethod().getName());
		}
		return JobIds.SCHEDULED_PREFIX + "runnable-" + Integer.toHexString(System.identityHashCode(runnable));
	}

	static String name(Task task) {
		ScheduledMethodRunnable methodRunnable = methodRunnable(task.getRunnable());
		if (methodRunnable != null) {
			Class<?> type = ClassUtils.getUserClass(methodRunnable.getTarget().getClass());
			return type.getSimpleName() + "." + methodRunnable.getMethod().getName();
		}
		return task.getRunnable().toString();
	}

	static String schedule(Task task) {
		if (task instanceof CronTask cronTask) {
			return cronTask.getExpression();
		}
		if (task instanceof FixedRateTask fixedRate) {
			return "fixedRate " + format(fixedRate.getIntervalDuration());
		}
		if (task instanceof FixedDelayTask fixedDelay) {
			return "fixedDelay " + format(fixedDelay.getIntervalDuration());
		}
		if (task instanceof OneTimeTask oneTime) {
			Duration delay = oneTime.getInitialDelayDuration();
			return delay == null || delay.isZero() ? "once" : "once after " + format(delay);
		}
		return "";
	}

	static boolean triggerable(Task task) {
		return methodRunnable(task.getRunnable()) != null || task.getRunnable() != null;
	}

	static void invoke(Task task) throws Exception {
		ScheduledMethodRunnable methodRunnable = methodRunnable(task.getRunnable());
		if (methodRunnable != null) {
			Method method = methodRunnable.getMethod();
			ReflectionUtils.makeAccessible(method);
			method.invoke(methodRunnable.getTarget());
			return;
		}
		task.getRunnable().run();
	}

	private static Runnable unwrap(Runnable runnable) {
		Class<?> type = runnable.getClass();
		while (type != null && type != Object.class) {
			for (String fieldName : new String[] { "delegate", "runnable", "target" }) {
				Field field = ReflectionUtils.findField(type, fieldName);
				if (field != null && Runnable.class.isAssignableFrom(field.getType())) {
					ReflectionUtils.makeAccessible(field);
					Object value = ReflectionUtils.getField(field, runnable);
					if (value instanceof Runnable nested && nested != runnable) {
						return nested;
					}
				}
			}
			type = type.getSuperclass();
		}
		return null;
	}

	private static String format(Duration duration) {
		if (duration == null) {
			return "0s";
		}
		if (duration.toDays() > 0 && duration.minusDays(duration.toDays()).isZero()) {
			return duration.toDays() + "d";
		}
		if (duration.toHours() > 0 && duration.minusHours(duration.toHours()).isZero()) {
			return duration.toHours() + "h";
		}
		if (duration.toMinutes() > 0 && duration.minusMinutes(duration.toMinutes()).isZero()) {
			return duration.toMinutes() + "m";
		}
		if (duration.toSeconds() > 0 && duration.minusSeconds(duration.toSeconds()).isZero()) {
			return duration.toSeconds() + "s";
		}
		return duration.toMillis() + "ms";
	}

}
