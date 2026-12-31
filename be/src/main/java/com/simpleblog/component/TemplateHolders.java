package com.simpleblog.component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.core.io.ClassPathResource;

/**
 * The holders of a template: each {@code {{name}}} is replaced by its value in one pass, so a value written inside another value is
 * never filled in again. Each value goes through the escape of its kind first: HTML for a page or an HTML mail, none for text.
 */
public final class TemplateHolders {

	private static final Pattern HOLDER = Pattern.compile("\\{\\{(\\w+)}}");

	private TemplateHolders() {
	}

	/** The template at the classpath path, read as UTF-8. */
	public static String load(String path) {
		try {
			return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
		}
		catch (IOException ex) {
			throw new UncheckedIOException("The template " + path + " cannot be read", ex);
		}
	}

	/** Fills every holder of the template; a holder without a value is an error, so none is left unfilled by mistake. */
	public static String fill(String template, Map<String, String> values, UnaryOperator<String> escape) {
		return HOLDER.matcher(template)
			.replaceAll((holder) -> Matcher.quoteReplacement(escape.apply(valueOf(values, holder.group(1)))));
	}

	private static String valueOf(Map<String, String> values, String name) {
		String value = values.get(name);
		if (value == null) {
			throw new IllegalArgumentException("No value for the holder " + name);
		}
		return value;
	}

}
