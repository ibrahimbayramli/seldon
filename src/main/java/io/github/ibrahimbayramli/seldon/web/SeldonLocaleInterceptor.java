package io.github.ibrahimbayramli.seldon.web;

import java.util.Locale;

import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Applies the Seldon language cookie without replacing the host {@code LocaleResolver}.
 */
final class SeldonLocaleInterceptor implements HandlerInterceptor {

	static final String COOKIE = "seldon-lang";

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		Locale locale = fromCookie(request);
		if (locale != null) {
			LocaleContextHolder.setLocale(locale);
		}
		return true;
	}

	static boolean matches(HttpServletRequest request, String basePath) {
		String relative = requestPath(request);
		return relative.equals(basePath) || relative.startsWith(basePath + "/");
	}

	static String requestPath(HttpServletRequest request) {
		String uri = request.getRequestURI();
		String context = request.getContextPath();
		String relative = context != null && !context.isEmpty() && uri.startsWith(context)
				? uri.substring(context.length())
				: uri;
		int semi = relative.indexOf(';');
		return semi >= 0 ? relative.substring(0, semi) : relative;
	}

	static Locale fromCookie(HttpServletRequest request) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return null;
		}
		for (Cookie cookie : cookies) {
			if (COOKIE.equals(cookie.getName())) {
				return parse(cookie.getValue());
			}
		}
		return null;
	}

	static Locale parse(String lang) {
		if (lang == null || lang.isBlank()) {
			return null;
		}
		String value = lang.trim().toLowerCase(Locale.ROOT);
		if (value.startsWith("tr")) {
			return Locale.forLanguageTag("tr");
		}
		if (value.startsWith("en")) {
			return Locale.ENGLISH;
		}
		return null;
	}

	static void writeCookie(HttpServletResponse response, Locale locale, String path) {
		Cookie cookie = new Cookie(COOKIE, locale.getLanguage());
		cookie.setPath(path == null || path.isBlank() ? "/" : path);
		cookie.setMaxAge(60 * 60 * 24 * 365);
		cookie.setHttpOnly(true);
		response.addCookie(cookie);
	}

}
