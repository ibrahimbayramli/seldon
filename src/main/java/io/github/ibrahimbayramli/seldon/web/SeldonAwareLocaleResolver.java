package io.github.ibrahimbayramli.seldon.web;

import java.util.Locale;
import java.util.TimeZone;

import org.springframework.context.i18n.LocaleContext;
import org.springframework.context.i18n.SimpleTimeZoneAwareLocaleContext;
import org.springframework.context.i18n.TimeZoneAwareLocaleContext;
import org.springframework.web.servlet.LocaleContextResolver;
import org.springframework.web.servlet.LocaleResolver;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Applies the Seldon language cookie on Seldon paths only, then delegates to the host resolver.
 */
public final class SeldonAwareLocaleResolver implements LocaleContextResolver {

	private final LocaleResolver delegate;
	private final String basePath;

	public SeldonAwareLocaleResolver(LocaleResolver delegate, String basePath) {
		this.delegate = delegate;
		this.basePath = basePath == null || basePath.isBlank() ? "/seldon" : basePath;
	}

	@Override
	public Locale resolveLocale(HttpServletRequest request) {
		Locale locale = seldonLocale(request);
		return locale != null ? locale : this.delegate.resolveLocale(request);
	}

	@Override
	public LocaleContext resolveLocaleContext(HttpServletRequest request) {
		Locale locale = seldonLocale(request);
		if (locale != null) {
			return new SimpleTimeZoneAwareLocaleContext(locale, timeZone(request));
		}
		if (this.delegate instanceof LocaleContextResolver contextResolver) {
			return contextResolver.resolveLocaleContext(request);
		}
		return () -> this.delegate.resolveLocale(request);
	}

	@Override
	public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
		this.delegate.setLocale(request, response, locale);
	}

	@Override
	public void setLocaleContext(HttpServletRequest request, HttpServletResponse response, LocaleContext localeContext) {
		if (this.delegate instanceof LocaleContextResolver contextResolver) {
			contextResolver.setLocaleContext(request, response, localeContext);
			return;
		}
		this.delegate.setLocale(request, response, localeContext == null ? null : localeContext.getLocale());
	}

	private Locale seldonLocale(HttpServletRequest request) {
		if (!SeldonLocaleInterceptor.matches(request, this.basePath)) {
			return null;
		}
		return SeldonLocaleInterceptor.fromCookie(request);
	}

	private TimeZone timeZone(HttpServletRequest request) {
		if (this.delegate instanceof LocaleContextResolver contextResolver) {
			LocaleContext context = contextResolver.resolveLocaleContext(request);
			if (context instanceof TimeZoneAwareLocaleContext aware) {
				return aware.getTimeZone();
			}
		}
		return null;
	}

}
