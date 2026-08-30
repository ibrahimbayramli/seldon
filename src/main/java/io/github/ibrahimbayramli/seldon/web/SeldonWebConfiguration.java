package io.github.ibrahimbayramli.seldon.web;

import java.nio.charset.StandardCharsets;

import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.templateresolver.SpringResourceTemplateResolver;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;
import org.thymeleaf.templatemode.TemplateMode;

import io.github.ibrahimbayramli.seldon.SeldonProperties;
import io.github.ibrahimbayramli.seldon.job.JobCatalog;
import io.github.ibrahimbayramli.seldon.job.JobControlService;
import io.github.ibrahimbayramli.seldon.job.JobHistoryService;
import io.github.ibrahimbayramli.seldon.job.JobStatsService;
import io.github.ibrahimbayramli.seldon.job.JobTriggerService;

@Configuration(proxyBeanMethods = false)
public class SeldonWebConfiguration implements WebMvcConfigurer {

	private final SeldonProperties properties;

	public SeldonWebConfiguration(SeldonProperties properties) {
		this.properties = properties;
	}

	@Bean
	public SeldonMessages seldonMessages() {
		return new SeldonMessages();
	}

	@Bean
	public ThymeleafViewResolver seldonViewResolver(SeldonMessages messages, ApplicationContext applicationContext) {
		SpringResourceTemplateResolver templates = new SpringResourceTemplateResolver();
		templates.setApplicationContext(applicationContext);
		templates.setPrefix("classpath:/seldon/templates/");
		templates.setSuffix(".html");
		templates.setTemplateMode(TemplateMode.HTML);
		templates.setCharacterEncoding(StandardCharsets.UTF_8.name());
		templates.setCheckExistence(true);
		templates.setCacheable(true);

		SpringTemplateEngine engine = new SpringTemplateEngine();
		engine.setEnableSpringELCompiler(true);
		engine.setTemplateResolver(templates);
		engine.setTemplateEngineMessageSource(messages.messageSource());

		ThymeleafViewResolver views = new ThymeleafViewResolver();
		views.setTemplateEngine(engine);
		views.setCharacterEncoding(StandardCharsets.UTF_8.name());
		views.setOrder(Ordered.HIGHEST_PRECEDENCE);
		views.setViewNames(new String[] { "seldon/*" });
		return views;
	}

	@Bean
	public SeldonController seldonController(
			SeldonProperties properties,
			JobCatalog catalog,
			JobTriggerService triggers,
			JobControlService controls,
			JobHistoryService history,
			JobStatsService stats,
			SeldonMessages messages,
			Environment environment) {
		return new SeldonController(properties, catalog, triggers, controls, history, stats, messages, environment);
	}

	@Bean
	public SeldonApiController seldonApiController(
			JobCatalog catalog,
			JobTriggerService triggers,
			JobControlService controls,
			JobHistoryService history,
			JobStatsService stats) {
		return new SeldonApiController(catalog, triggers, controls, history, stats);
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new SeldonLocaleInterceptor())
				.addPathPatterns(this.properties.getPath() + "/**", this.properties.getPath());
	}

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		registry.addResourceHandler(this.properties.getPath() + "/assets/**")
				.addResourceLocations("classpath:/seldon/static/");
	}

}
