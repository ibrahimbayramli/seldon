package io.github.ibrahimbayramli.seldon.autoconfigure;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.env.Environment;
import org.springframework.web.servlet.LocaleResolver;

import io.github.ibrahimbayramli.seldon.web.SeldonAwareLocaleResolver;

/**
 * Wraps the host {@link LocaleResolver} so Seldon can honor its own language cookie.
 */
public class SeldonLocaleResolverPostProcessor implements BeanPostProcessor, BeanFactoryAware {

	private BeanFactory beanFactory;

	@Override
	public void setBeanFactory(BeanFactory beanFactory) {
		this.beanFactory = beanFactory;
	}

	@Override
	public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
		if (bean instanceof LocaleResolver resolver && !(bean instanceof SeldonAwareLocaleResolver)
				&& this.beanFactory != null) {
			String path = this.beanFactory.getBean(Environment.class).getProperty("seldon.path", "/seldon");
			return new SeldonAwareLocaleResolver(resolver, path);
		}
		return bean;
	}

}
