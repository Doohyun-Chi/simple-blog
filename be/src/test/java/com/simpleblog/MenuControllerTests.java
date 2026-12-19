package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/**
 * GET /public/api/v1/menus for a visitor and for a signed-in user. The checks are about what the API does, found by type and by
 * filter rather than by position, so the content of menu.json can change without touching them.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MenuControllerTests {

	private static final String MENUS = "/public/api/v1/menus";

	private static final String USER = "/public/api/v1/user";

	/** A string value that still holds a {name} placeholder, in a label or a slug. */
	private static final Pattern UNFILLED = Pattern.compile("\"[^\"]*\\{[A-Za-z]+\\}[^\"]*\"");

	private static final String LOGIN_ITEMS = "$..[?(@.type == 'login')]";

	@Autowired
	private MockMvc mockMvc;

	private static RequestPostProcessor signedIn(long userId) {
		return TestUsers.signedInWithId("menu@example.com", userId);
	}

	@Test
	void answersAVisitorWithNoStoreAndALoginItemWithoutUriOrSlug() throws Exception {
		this.mockMvc.perform(get(MENUS))
			.andExpect(status().isOk())
			.andExpect(header().string("Cache-Control", containsString("no-store")))
			// Depends on menu.json: it must hold at least one login item for a visitor. Removing every login item fails this check.
			.andExpect(jsonPath(LOGIN_ITEMS).exists())
			.andExpect(jsonPath(LOGIN_ITEMS + ".uri").doesNotExist())
			.andExpect(jsonPath(LOGIN_ITEMS + ".slug").doesNotExist())
			.andExpect(jsonPath("$..default").doesNotExist())
			.andExpect(jsonPath("$..anonymous").doesNotExist());
		assertThat(UNFILLED.matcher(menuOf(null)).find()).isFalse();
	}

	@Test
	void givesASignedInUserNoLoginItemAndNoDefaultOrAnonymousField() throws Exception {
		this.mockMvc.perform(get(MENUS).with(signedIn(301)))
			.andExpect(status().isOk())
			.andExpect(jsonPath(LOGIN_ITEMS).doesNotExist())
			.andExpect(jsonPath("$..default").doesNotExist())
			.andExpect(jsonPath("$..anonymous").doesNotExist());
		assertThat(UNFILLED.matcher(menuOf(signedIn(301))).find()).isFalse();
	}

	@Test
	void showsTheSavedNickAndSlugsInTheMenu() throws Exception {
		saveSetting(302, "Chi", "me", "work-1");
		// The nickname label is {nickname} in menu.json: the one check here that relies on the file's placeholder.
		this.mockMvc.perform(get(MENUS).with(signedIn(302)))
			.andExpect(jsonPath("$..label").value(hasItem("Chi")))
			.andExpect(jsonPath("$..slug").value(hasItem("me")))
			.andExpect(jsonPath("$..slug").value(hasItem("work-1")));
		assertThat(UNFILLED.matcher(menuOf(signedIn(302))).find()).isFalse();
	}

	@Test
	void storesABlankNickAsNullAndLeavesNoPlaceholderInTheMenu() throws Exception {
		saveSetting(303, "   ", "me", "work-1");
		this.mockMvc.perform(get(USER).with(signedIn(303)))
			.andExpect(jsonPath("$.nick").value(nullValue()));
		assertThat(UNFILLED.matcher(menuOf(signedIn(303))).find()).isFalse();
	}

	private void saveSetting(long userId, String nick, String aboutSlug, String workingSlug) throws Exception {
		this.mockMvc.perform(put(USER).with(signedIn(userId)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
			.content(body(nick, aboutSlug, workingSlug)))
			.andExpect(status().isOk());
	}

	/** The menu's JSON for a requester; null for a visitor without a session. */
	private String menuOf(RequestPostProcessor requester) throws Exception {
		var request = get(MENUS);
		if (requester != null) {
			request.with(requester);
		}
		return this.mockMvc.perform(request).andReturn().getResponse().getContentAsString();
	}

	private static String body(String nick, String aboutSlug, String workingSlug) {
		return """
				{"nick": "%s", "mainTheme": "For Vibers", "subTheme": "", "aboutName": "About me", "aboutSlug": "%s",
				 "workingName": "Work", "workingSlug": "%s", "idleInterval": 5}""".formatted(nick, aboutSlug, workingSlug);
	}

}
