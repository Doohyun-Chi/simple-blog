package com.simpleblog.component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;

import com.simpleblog.dto.MenuItem;
import com.simpleblog.dto.MenuTemplateItem;
import com.simpleblog.entity.MenuType;
import com.simpleblog.entity.UserSetting;
import org.springframework.stereotype.Component;

/**
 * Turns the menu template into the answer for one requester: fills the placeholders, swaps the items that have an anonymous
 * replacement for a visitor without a session, and drops the template-only fields {@code default}, {@code anonymous} and
 * {@code signedIn}.
 */
@Component
public class MenuResolver {

	/**
	 * The menu for a user, with their {@code setting} (null when they have no row yet) or for a visitor, where {@code anonymous} is
	 * true and the setting is null. An item of type {@code login} is only for a visitor, so a user's menu leaves it out, and an item
	 * with {@code signedIn} is only for a user, so a visitor's menu leaves it out.
	 */
	public List<MenuItem> resolve(List<MenuTemplateItem> items, UserSetting setting, boolean anonymous) {
		return items.stream()
			.filter((item) -> visibleTo(item, anonymous))
			.map((item) -> resolved(item, setting, anonymous))
			.toList();
	}

	private static boolean visibleTo(MenuTemplateItem item, boolean anonymous) {
		if (anonymous) {
			return !Boolean.TRUE.equals(item.signedIn());
		}
		return item.type() != MenuType.LOGIN;
	}

	private MenuItem resolved(MenuTemplateItem item, UserSetting setting, boolean anonymous) {
		if (anonymous && item.anonymous() != null) {
			return loginOf(item);
		}
		return filledOf(item, setting, anonymous);
	}

	/** The login item a visitor sees in place of an item that has an anonymous replacement. */
	private static MenuItem loginOf(MenuTemplateItem item) {
		return new MenuItem(
				item.anonymous().icon(),
				item.anonymous().label(),
				MenuType.LOGIN,
				null,
				null,
				null,
				null);
	}

	/** The item with its placeholders filled for the user, and its collection resolved the same way. */
	private MenuItem filledOf(MenuTemplateItem item, UserSetting setting, boolean anonymous) {
		Map<String, String> defaults = Objects.requireNonNullElse(item.defaults(), Map.of());
		List<MenuItem> collection = item.collection() == null ? null : resolve(item.collection(), setting, anonymous);
		return new MenuItem(
				item.icon(),
				filled(item.label(), defaults, setting),
				item.type(),
				filled(item.uri(), defaults, setting),
				filled(item.slug(), defaults, setting),
				collection,
				Boolean.TRUE.equals(item.always()) ? Boolean.TRUE : null);
	}

	/** Replaces each placeholder once, in one pass, so a value that holds a token (a nick name) is never filled again. */
	private static String filled(String text, Map<String, String> defaults, UserSetting setting) {
		if (text == null) {
			return null;
		}
		return MenuPlaceholder.TOKEN.matcher(text).replaceAll((match) -> valueOf(match.group(1), defaults, setting));
	}

	private static String valueOf(String key, Map<String, String> defaults, UserSetting setting) {
		String value = MenuPlaceholder.named(key).map((placeholder) -> placeholder.valueOf(setting, defaults)).orElse("{" + key + "}");
		return Matcher.quoteReplacement(value);
	}

}
