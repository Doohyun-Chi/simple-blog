package com.simpleblog;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/** GET /public/api/v1/menus for a visitor, a signed-in user with and without a personalization. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MenuControllerTests {

	private static final String MENUS = "/public/api/v1/menus";

	private static final String USER = "/public/api/v1/user";

	/** The index of the Profile collection in the menu of be/apispec.yaml's example. */
	private static final String PROFILE = "$.menus[6].collection";

	/** The same Profile collection in a signed-in user's menu, which has no 로그인 item. */
	private static final String SIGNED_PROFILE = "$.menus[5].collection";

	@Autowired
	private MockMvc mockMvc;

	private static RequestPostProcessor signedIn(long userId) {
		return TestUsers.signedInWithId("menu@example.com", userId);
	}

	@Test
	void answersTheAnonymousMenuWithDefaultsAndALoginInPlaceOfSettings() throws Exception {
		this.mockMvc.perform(get(MENUS))
			.andExpect(status().isOk())
			.andExpect(header().string("Cache-Control", containsString("no-store")))
			.andExpect(jsonPath("$.menus[0].label").value("새글"))
			.andExpect(jsonPath("$.menus[0].always").value(true))
			.andExpect(jsonPath("$.menus[1].type").value("login"))
			.andExpect(jsonPath("$.menus[1].label").value("로그인"))
			.andExpect(jsonPath("$.menus[1].always").value(true))
			.andExpect(jsonPath("$.menus[1].uri").doesNotExist())
			.andExpect(jsonPath("$.menus[1].slug").doesNotExist())
			.andExpect(jsonPath("$.menus[5].collection[0].slug").value("how-to-use-for-your-effectiveness"))
			.andExpect(jsonPath("$.menus[6].label").value("Profile"))
			.andExpect(jsonPath(PROFILE + "[0].label").value("About"))
			.andExpect(jsonPath(PROFILE + "[0].slug").value("about"))
			.andExpect(jsonPath(PROFILE + "[1].slug").value("my-working-places"))
			.andExpect(jsonPath(PROFILE + "[2].type").value("login"))
			.andExpect(jsonPath(PROFILE + "[2].label").value("로그인"))
			.andExpect(jsonPath(PROFILE + "[2].icon").value("login"))
			.andExpect(jsonPath(PROFILE + "[2].uri").doesNotExist())
			.andExpect(jsonPath("$..default").doesNotExist())
			.andExpect(jsonPath("$..anonymous").doesNotExist());
	}

	@Test
	void answersASignedInUserWithoutRowWithTheDefaultsAndTheirSettings() throws Exception {
		this.mockMvc.perform(get(MENUS).with(signedIn(301)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.menus[1].label").value("태그"))
			.andExpect(jsonPath("$..[?(@.type == 'login')]").doesNotExist())
			.andExpect(jsonPath("$.menus[5].label").value("Profile"))
			.andExpect(jsonPath(SIGNED_PROFILE + "[0].label").value("About"))
			.andExpect(jsonPath(SIGNED_PROFILE + "[0].slug").value("about"))
			.andExpect(jsonPath(SIGNED_PROFILE + "[1].slug").value("my-working-places"))
			.andExpect(jsonPath(SIGNED_PROFILE + "[2].type").value("uri"))
			.andExpect(jsonPath(SIGNED_PROFILE + "[2].uri").value("/user"))
			.andExpect(jsonPath("$..type").value(not(hasItem("login"))));
	}

	@Test
	void fillsThePlaceholdersFromTheSavedPersonalization() throws Exception {
		this.mockMvc.perform(put(USER).with(signedIn(302)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body("Chi", "me", "work-1")))
			.andExpect(status().isOk());
		this.mockMvc.perform(get(MENUS).with(signedIn(302)))
			.andExpect(jsonPath("$.menus[5].label").value("Chi"))
			.andExpect(jsonPath(SIGNED_PROFILE + "[0].label").value("About"))
			.andExpect(jsonPath(SIGNED_PROFILE + "[0].slug").value("me"))
			.andExpect(jsonPath(SIGNED_PROFILE + "[1].slug").value("work-1"))
			.andExpect(jsonPath(SIGNED_PROFILE + "[2].uri").value("/user"))
			.andExpect(jsonPath("$..type").value(not(hasItem("login"))));
	}

	@Test
	void takesTheDefaultForABlankNickName() throws Exception {
		this.mockMvc.perform(put(USER).with(signedIn(303)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body("   ", "me", "work-1")))
			.andExpect(status().isOk());
		this.mockMvc.perform(get(MENUS).with(signedIn(303)))
			.andExpect(jsonPath("$.menus[5].label").value("Profile"))
			.andExpect(jsonPath(SIGNED_PROFILE + "[0].label").value("About"))
			.andExpect(jsonPath(SIGNED_PROFILE + "[0].slug").value("me"));
		this.mockMvc.perform(get(USER).with(signedIn(303)))
			.andExpect(jsonPath("$.nick").value(nullValue()));
	}

	private static String body(String nick, String aboutSlug, String workingSlug) {
		return """
				{"nick": "%s", "mainTheme": "For Vibers", "subTheme": "", "aboutName": "About me", "aboutSlug": "%s",
				 "workingName": "Work", "workingSlug": "%s", "idleInterval": 5}""".formatted(nick, aboutSlug, workingSlug);
	}

}
