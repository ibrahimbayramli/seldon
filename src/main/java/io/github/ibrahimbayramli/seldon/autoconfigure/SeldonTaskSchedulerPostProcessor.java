package io.github.ibrahimbayramli.seldon.autoconfigure;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.scheduling.TaskScheduler;

import io.github.ibrahimbayramli.seldon.discovery.SeldonTaskScheduler;
import io.github.ibrahimbayramli.seldon.job.ExecutionTracker;
import io.github.ibrahimbayramli.seldon.job.PauseRegistry;

/**
 * Wraps the host {@link TaskScheduler} so Seldon can record history and skip paused jobs.
 */
public class SeldonTaskSchedulerPostProcessor implements BeanPostProcessor, BeanFactoryAware {

	private BeanFactory beanFactory;

	@Override
	public void setBeanFactory(BeanFactory beanFactory) {
		this.beanFactory = beanFactory;
	}

	@Override
	public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
		if (bean instanceof TaskScheduler scheduler && !(bean instanceof SeldonTaskScheduler)
				&& this.beanFactory != null) {
			return new SeldonTaskScheduler(
					scheduler,
					this.beanFactory.getBean(ExecutionTracker.class),
					this.beanFactory.getBean(PauseRegistry.class));
		}
		return bean;
	}

}
