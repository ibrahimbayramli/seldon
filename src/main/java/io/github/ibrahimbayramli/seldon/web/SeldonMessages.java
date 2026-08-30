package io.github.ibrahimbayramli.seldon.web;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.context.MessageSource;
import org.springframework.context.support.ResourceBundleMessageSource;

/**
 * Isolated message bundle so Seldon does not replace the host application's {@link MessageSource}.
 */
public final class SeldonMessages {

	private final ResourceBundleMessageSource source;

	public SeldonMessages() {
		ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
		messages.setBasename("seldon/messages");
		messages.setDefaultEncoding(StandardCharsets.UTF_8.name());
		messages.setFallbackToSystemLocale(false);
		messages.setDefaultLocale(Locale.ENGLISH);
		this.source = messages;
	}

	public MessageSource messageSource() {
		return this.source;
	}

	public String get(String code, Locale locale, Object... args) {
		return this.source.getMessage(code, args, locale);
	}

}
