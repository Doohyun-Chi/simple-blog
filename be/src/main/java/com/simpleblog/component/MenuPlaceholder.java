package com.simpleblog.component;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;

import com.simpleblog.entity.UserSetting;

/**
 * The placeholders of the menu template, see be/apispec.yaml and {@code menu.json}: {@code {nickname}}, {@code {profile}} and
 * {@code {career}}. Each one reads its value from the user's personalization, and takes the default of the item when that is null.
 */
public enum MenuPlaceholder {

	NICKNAME("nickname", UserSetting::nick), PROFILE("profile", UserSetting::aboutSlug), CAREER("career", UserSetting::workingSlug);

	/** A placeholder written in a template text: the name between the braces. */
	static final Pattern TOKEN = Pattern.compile("\\{([A-Za-z]+)}");

	private final String key;

	private final Function<UserSetting, String> saved;

	MenuPlaceholder(String key, Function<UserSetting, String> saved) {
		this.key = key;
		this.saved = saved;
	}

	/** The name between the braces, which is also the key of the item's {@code default}. */
	public String key() {
		return this.key;
	}

	/** The placeholder with this name, empty for any other name. */
	public static Optional<MenuPlaceholder> named(String key) {
		return Arrays.stream(values()).filter((placeholder) -> placeholder.key.equals(key)).findFirst();
	}

	/** The saved value when the user has one (null for a visitor or a user without a row), else the default of the item. */
	public String valueOf(UserSetting setting, Map<String, String> defaults) {
		String value = setting == null ? null : this.saved.apply(setting);
		return value != null ? value : defaults.get(this.key);
	}

}
