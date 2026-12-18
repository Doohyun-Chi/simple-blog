package com.simpleblog.component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.stream.Stream;

import com.simpleblog.dto.MenuTemplateItem;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * The header menu template, {@code menu.json} on the classpath, read once when the server starts (be/apispec.yaml, menu caching).
 * A template that breaks the rules of the menu (an {@code always} below the top level, a placeholder without a default) stops the
 * start instead of being served.
 */
@Component
public class MenuTemplate {

	static final String RESOURCE = "menu.json";

	private final List<MenuTemplateItem> items;

	public MenuTemplate(ObjectMapper mapper) {
		this.items = parse(mapper, read());
	}

	/** The entries of the menu, in the order the header shows them. */
	public List<MenuTemplateItem> items() {
		return this.items;
	}

	static List<MenuTemplateItem> parse(ObjectMapper mapper, String json) {
		List<MenuTemplateItem> items = mapper.readValue(json, new TypeReference<List<MenuTemplateItem>>() {
		});
		check(items, true);
		return items;
	}

	private static String read() {
		try {
			return new ClassPathResource(RESOURCE).getContentAsString(StandardCharsets.UTF_8);
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Cannot read " + RESOURCE, ex);
		}
	}

	private static void check(List<MenuTemplateItem> items, boolean topLevel) {
		for (MenuTemplateItem item : items) {
			if (!topLevel && item.always() != null) {
				throw new IllegalStateException("always is only allowed on a top-level menu item: " + item.label());
			}
			Map<String, String> defaults = Objects.requireNonNullElse(item.defaults(), Map.of());
			Stream.of(item.label(), item.uri(), item.slug()).filter(Objects::nonNull).forEach((text) -> checkPlaceholders(text, defaults));
			if (item.collection() != null) {
				check(item.collection(), false);
			}
		}
	}

	private static void checkPlaceholders(String text, Map<String, String> defaults) {
		Matcher matcher = MenuPlaceholder.TOKEN.matcher(text);
		while (matcher.find()) {
			String key = matcher.group(1);
			if (MenuPlaceholder.named(key).isEmpty() || !defaults.containsKey(key)) {
				throw new IllegalStateException("menu placeholder {" + key + "} needs a known name and a default: " + text);
			}
		}
	}

}
