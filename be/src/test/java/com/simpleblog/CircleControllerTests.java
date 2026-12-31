package com.simpleblog;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** The circle endpoints against H2, with the users and the circle {@code team-alpha} of {@link CircleFixtures}. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = CircleFixtures.SQL)
class CircleControllerTests {

	private static final String CIRCLES = "/public/api/v1/circles";

	@Autowired
	private MockMvc mockMvc;

	@Test
	void aVisitorWithoutASessionIsAnsweredUnauthorized() throws Exception {
		this.mockMvc.perform(get(CIRCLES)).andExpect(status().isUnauthorized());
	}

	@Test
	void listsTheCirclesOfTheUserWithTheOwnMembership() throws Exception {
		this.mockMvc.perform(get(CIRCLES).with(TestUsers.signedInWithId("editor@example.com", 102)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.circles[*].slug", hasItem("team-alpha")))
			.andExpect(jsonPath("$.circles[0].myRole").value("CREW"))
			.andExpect(jsonPath("$.circles[0].myPermissionGroup").value("EDITOR"))
			.andExpect(jsonPath("$.circles[0].myPermissions", hasItem("ADD")))
			.andExpect(jsonPath("$.circles[0].myPermissions", hasItem("PUBLISH")));
	}

	@Test
	void createsACircleWithTheCreatorAsTheFirstCaptain() throws Exception {
		this.mockMvc.perform(post(CIRCLES).with(TestUsers.signedInWithId("outsider@example.com", 104)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"slug\": \"team-beta\", \"name\": \"Team Beta\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.slug").value("team-beta"))
			.andExpect(jsonPath("$.allowCoedit").value(false))
			.andExpect(jsonPath("$.myRole").value("CAPTAIN"))
			.andExpect(jsonPath("$.myPermissionGroup").value("ALL"));
	}

	@Test
	void answersAUsedSlugWithConflict() throws Exception {
		this.mockMvc.perform(post(CIRCLES).with(TestUsers.signedInWithId("outsider@example.com", 104)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"slug\": \"team-alpha\", \"name\": \"Again\"}"))
			.andExpect(status().isConflict());
	}

	@Test
	void rejectsASlugOutsideThePostSlugRuleWithBadRequest() throws Exception {
		this.mockMvc.perform(post(CIRCLES).with(TestUsers.signedInWithId("outsider@example.com", 104)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"slug\": \"bad slug!\", \"name\": \"Bad\"}"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void showsTheCircleToAMemberAndAnswersAnOutsiderNotFound() throws Exception {
		this.mockMvc.perform(get(CIRCLES + "/team-alpha").with(TestUsers.signedInWithId("reader@example.com", 103)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.name").value("Team Alpha"))
			.andExpect(jsonPath("$.myRole").value("CREW"));
		this.mockMvc.perform(get(CIRCLES + "/team-alpha").with(TestUsers.signedInWithId("outsider@example.com", 104)))
			.andExpect(status().isNotFound());
	}

	@Test
	void letsOnlyACaptainChangeTheCircleAndNotItsSlug() throws Exception {
		String body = "{\"name\": \"Team Alpha Two\", \"desc\": \"\", \"allowCoedit\": true}";
		this.mockMvc.perform(put(CIRCLES + "/team-alpha").with(TestUsers.signedInWithId("editor@example.com", 102)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isForbidden());
		this.mockMvc.perform(put(CIRCLES + "/team-alpha").with(TestUsers.signedInWithId("captain@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.slug").value("team-alpha"))
			.andExpect(jsonPath("$.name").value("Team Alpha Two"))
			.andExpect(jsonPath("$.desc").value(org.hamcrest.Matchers.nullValue()))
			.andExpect(jsonPath("$.allowCoedit").value(true));
	}

	@Test
	void requiresAllowCoeditWhenChangingTheCircle() throws Exception {
		this.mockMvc.perform(put(CIRCLES + "/team-alpha").with(TestUsers.signedInWithId("captain@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Team Alpha\"}"))
			.andExpect(status().isBadRequest());
	}

}
