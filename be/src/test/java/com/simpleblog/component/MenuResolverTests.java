package com.simpleblog.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.List;

import com.simpleblog.dto.MenuItem;
import com.simpleblog.dto.MenuTemplateItem;
import com.simpleblog.entity.MenuType;
import com.simpleblog.entity.UserSetting;
import com.simpleblog.entity.UserSetting.LinkSetting;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class MenuResolverTests {

	private final MenuResolver resolver = new MenuResolver();

	private static List<MenuTemplateItem> template(String json) {
		return MenuTemplate.parse(new ObjectMapper(), json);
	}

	private static UserSetting settingWith(String nick, String aboutSlug, String workingSlug) {
		UserSetting setting = UserSetting.defaultsFor(7);
		setting.change(nick, "For Vibers", "", new LinkSetting("나의 꿈", aboutSlug), new LinkSetting("일", workingSlug), 5,
				LocalDateTime.of(2026, 12, 19, 9, 0));
		return setting;
	}

	@Test
	void aVisitorKeepsATopLevelLoginAsALoginWithoutUriOrSlug() {
		List<MenuTemplateItem> items = template("[{\"icon\":\"login\",\"label\":\"로그인\",\"type\":\"login\",\"always\":true}]");
		assertThat(this.resolver.resolve(items, null, true))
			.containsExactly(new MenuItem("login", "로그인", MenuType.LOGIN, null, null, null, true));
	}

	@Test
	void aVisitorKeepsLoginAtAnyLevel() {
		List<MenuTemplateItem> items = loginAtBothLevels();
		List<MenuItem> visitor = this.resolver.resolve(items, null, true);
		assertThat(visitor).extracting(MenuItem::label).containsExactly("로그인", "Profile");
		assertThat(visitor.get(1).collection()).extracting(MenuItem::type).containsExactly(MenuType.SLUG, MenuType.LOGIN);
	}

	@Test
	void aSignedInUserGetsNoLoginItemAtAnyLevelAndKeepsTheOthers() {
		List<MenuItem> user = this.resolver.resolve(loginAtBothLevels(), settingWith("Chi", "me", "w"), false);
		assertThat(user).extracting(MenuItem::label).containsExactly("Profile");
		assertThat(user.get(0).collection()).extracting(MenuItem::label).containsExactly("About");
		assertThat(user).noneMatch((item) -> item.type() == MenuType.LOGIN);
	}

	/** A top-level login and a collection with a login inside it, next to an ordinary entry. */
	private static List<MenuTemplateItem> loginAtBothLevels() {
		return template("""
				[{"icon":"login","label":"로그인","type":"login","always":true},
				 {"icon":"user","label":"Profile","type":"collection","collection":[
				   {"icon":"user","label":"About","type":"slug","slug":"about"},
				   {"icon":"login","label":"로그인","type":"login"}]}]""");
	}

	@Test
	void aCollectionsOwnLabelIsFilledWithTheSavedNickOrItsDefault() {
		List<MenuTemplateItem> items = template("""
				[{"icon":"user","label":"{nickname}","type":"collection","default":{"nickname":"Profile"},"collection":[
				  {"icon":"user","label":"About","type":"slug","slug":"{profile}","default":{"profile":"about"}}]}]""");
		assertThat(this.resolver.resolve(items, settingWith("Chi", "me", "w"), false).get(0).label()).isEqualTo("Chi");
		assertThat(this.resolver.resolve(items, settingWith(null, "me", "w"), false).get(0).label()).isEqualTo("Profile");
		assertThat(this.resolver.resolve(items, null, true).get(0).label()).isEqualTo("Profile");
	}

	@Test
	void aSavedValueReplacesTheDefaultAndANullOneTakesIt() {
		List<MenuTemplateItem> items = template("[{\"icon\":\"user\",\"label\":\"{nickname}\",\"type\":\"slug\",\"slug\":\"{profile}\","
				+ "\"default\":{\"nickname\":\"Profile\",\"profile\":\"about\"}}]");
		assertThat(this.resolver.resolve(items, settingWith("Chi", "me", "w"), false).get(0).label()).isEqualTo("Chi");
		assertThat(this.resolver.resolve(items, settingWith(null, "me", "w"), false).get(0).label()).isEqualTo("Profile");
		assertThat(this.resolver.resolve(items, null, false).get(0).slug()).isEqualTo("about");
	}

	@Test
	void aNickNameIsNeverFilledAgainAndKeepsItsDollarSignsAndBackslashes() {
		List<MenuTemplateItem> items = template(
				"[{\"icon\":\"user\",\"label\":\"{nickname}\",\"type\":\"slug\",\"slug\":\"{career}\",\"default\":{\"nickname\":\"P\",\"career\":\"c\"}}]");
		MenuItem item = this.resolver.resolve(items, settingWith("{career} $1 \\x", "me", "work"), false).get(0);
		assertThat(item.label()).isEqualTo("{career} $1 \\x");
		assertThat(item.slug()).isEqualTo("work");
	}

	@Test
	void alwaysIsOnlyKeptWhenTrueAndTheAnonymousReplacementIsLogin() {
		List<MenuTemplateItem> items = template("""
				[{"icon":"file-plus","label":"새글","type":"uri","uri":"/write","always":true},
				 {"icon":"settings","label":"Settings","type":"uri","uri":"/user","anonymous":{"icon":"login","label":"로그인"}}]""");
		List<MenuItem> visitor = this.resolver.resolve(items, null, true);
		assertThat(visitor.get(0).always()).isTrue();
		assertThat(visitor.get(1)).isEqualTo(new MenuItem("login", "로그인", MenuType.LOGIN, null, null, null, null));
		List<MenuItem> user = this.resolver.resolve(items, null, false);
		assertThat(user.get(1)).isEqualTo(new MenuItem("settings", "Settings", MenuType.URI, "/user", null, null, null));
	}

	@Test
	void aVisitorDoesNotSeeAnItemWithSignedInButASignedInUserDoes() {
		List<MenuTemplateItem> items = template("""
				[{"icon":"file-plus","label":"Write","type":"uri","uri":"/write","signedIn":true},
				 {"icon":"list","label":"Group","type":"collection","collection":[
				   {"icon":"edit","label":"Hidden","type":"uri","uri":"/h","signedIn":true},
				   {"icon":"tags","label":"Tags","type":"uri","uri":"/tags"}]},
				 {"icon":"tags","label":"Shown","type":"uri","uri":"/shown","signedIn":false}]""");
		List<MenuItem> visitor = this.resolver.resolve(items, null, true);
		assertThat(visitor).extracting(MenuItem::label).containsExactly("Group", "Shown");
		assertThat(visitor.get(0).collection()).extracting(MenuItem::label).containsExactly("Tags");
		List<MenuItem> user = this.resolver.resolve(items, settingWith("Chi", "me", "w"), false);
		assertThat(user).extracting(MenuItem::label).containsExactly("Write", "Group", "Shown");
		assertThat(user.get(1).collection()).extracting(MenuItem::label).containsExactly("Hidden", "Tags");
	}

	@Test
	void stopsTheStartWhenATemplateHasAnUnknownType() {
		assertThatThrownBy(() -> template("[{\"icon\":\"a\",\"label\":\"x\",\"type\":\"bogus\",\"uri\":\"/x\"}]"))
			.hasRootCauseMessage("Unknown menu type: bogus");
	}

	@Test
	void stopsTheStartWhenATemplateBreaksTheRules() {
		assertThatThrownBy(() -> template("[{\"icon\":\"a\",\"label\":\"x\",\"type\":\"collection\",\"collection\":"
				+ "[{\"icon\":\"a\",\"label\":\"y\",\"type\":\"uri\",\"uri\":\"/x\",\"always\":true}]}]"))
			.hasMessageContaining("always");
		assertThatThrownBy(() -> template("[{\"icon\":\"a\",\"label\":\"{nickname}\",\"type\":\"uri\",\"uri\":\"/x\"}]"))
			.hasMessageContaining("{nickname}");
		assertThatThrownBy(() -> template("[{\"icon\":\"a\",\"label\":\"{nope}\",\"type\":\"uri\",\"uri\":\"/x\",\"default\":{\"nope\":\"1\"}}]"))
			.hasMessageContaining("{nope}");
	}

}
