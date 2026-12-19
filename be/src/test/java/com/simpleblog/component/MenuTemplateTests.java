package com.simpleblog.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.simpleblog.dto.MenuItem;
import com.simpleblog.dto.MenuTemplateItem;
import com.simpleblog.entity.MenuType;
import com.simpleblog.entity.UserSetting;
import com.simpleblog.entity.UserSetting.LinkSetting;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

/**
 * The checks on the real menu.json that the test rule allows: that it reads and passes its validation, that no placeholder is left
 * unfilled, and that each item has the field its type needs. They never check its order, names or count.
 */
class MenuTemplateTests {

	/**
	 * The check of each kind of menu item. A kind without an entry fails the test, so a new kind must add its check here.
	 * A login item has nothing to check: its icon and label are the answer's, and it has no uri or slug.
	 */
	private static final Map<MenuType, Consumer<MenuItem>> FIELD_CHECKS = new EnumMap<>(MenuType.class);

	static {
		FIELD_CHECKS.put(MenuType.URI, (item) -> assertThat(item.uri()).as("uri item '%s'", item.label()).isNotNull());
		FIELD_CHECKS.put(MenuType.SLUG, (item) -> assertThat(item.slug()).as("slug item '%s'", item.label()).isNotNull());
		FIELD_CHECKS.put(MenuType.COLLECTION, (item) -> {
			assertThat(item.collection()).as("collection '%s'", item.label()).isNotEmpty();
			assertFieldsOfType(item.collection());
		});
		FIELD_CHECKS.put(MenuType.LOGIN, (item) -> {
		});
	}

	private final MenuResolver resolver = new MenuResolver();

	private static UserSetting settingWith(String nick, String aboutSlug, String workingSlug) {
		UserSetting setting = UserSetting.defaultsFor(7);
		setting.change(nick, "For Vibers", "", new LinkSetting("나의 꿈", aboutSlug), new LinkSetting("일", workingSlug), 5,
				LocalDateTime.of(2026, 12, 19, 9, 0));
		return setting;
	}

	@Test
	void theShippedMenuJsonReadsPassesItsValidationAndLeavesNoPlaceholder() {
		assertThatCode(() -> new MenuTemplate(new ObjectMapper())).doesNotThrowAnyException();
		List<MenuTemplateItem> items = new MenuTemplate(new ObjectMapper()).items();
		assertNoPlaceholder(this.resolver.resolve(items, null, true));
		assertNoPlaceholder(this.resolver.resolve(items, null, false));
		assertNoPlaceholder(this.resolver.resolve(items, settingWith("Chi", "me", "work"), false));
	}

	@Test
	void theShippedMenuJsonGivesEachItemTheFieldItsTypeNeeds() {
		List<MenuTemplateItem> items = new MenuTemplate(new ObjectMapper()).items();
		assertFieldsOfType(this.resolver.resolve(items, null, true));
		assertFieldsOfType(this.resolver.resolve(items, settingWith("Chi", "me", "work"), false));
	}

	private static void assertNoPlaceholder(List<MenuItem> menus) {
		for (MenuItem item : menus) {
			Stream.of(item.label(), item.uri(), item.slug()).filter(Objects::nonNull)
				.forEach((text) -> assertThat(MenuPlaceholder.TOKEN.matcher(text).find())
					.as("an unfilled placeholder is left in '%s'", text)
					.isFalse());
			if (item.collection() != null) {
				assertNoPlaceholder(item.collection());
			}
		}
	}

	private static void assertFieldsOfType(List<MenuItem> menus) {
		for (MenuItem item : menus) {
			Consumer<MenuItem> check = Objects.requireNonNull(FIELD_CHECKS.get(item.type()),
					() -> "no field check for menu type " + item.type());
			check.accept(item);
		}
	}

}
