package com.simpleblog;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.jdbc.Sql;

/**
 * The notification API (be/apispec.yaml, Notifications). The session user is 101; alerts of 101 are 1 to 3, one of 102 is 4, one not yet
 * published is 5. Each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL })
class NotificationControllerTests {

	private static final String BASE = "/public/api/v1/notifications";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void alerts() {
		insert(1, 101, "'2026-12-01 10:00:00'", "'2026-12-01 10:05:00'", "'first'");
		insert(2, 101, "'2026-12-02 10:00:00'", null, "'second'");
		insert(3, 101, "'2026-12-03 10:00:00'", null, "'third'");
		insert(4, 102, "'2026-12-03 10:00:00'", null, "'someone else'");
		insert(5, 101, null, null, "'waiting'");
	}

	@Test
	void aVisitorWithoutASessionIsRefused() throws Exception {
		this.mockMvc.perform(get(BASE + "/unread-count")).andExpect(status().isUnauthorized());
		this.mockMvc.perform(get(BASE)).andExpect(status().isUnauthorized());
		this.mockMvc.perform(get(BASE + "/1")).andExpect(status().isUnauthorized());
		this.mockMvc.perform(put(BASE + "/1").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"read\": true}"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void theCountIsOfTheUnreadPublishedAlertsOfTheSessionUser() throws Exception {
		this.mockMvc.perform(get(BASE + "/unread-count").with(signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.count").value(2))
			.andExpect(jsonPath("$.nextPollSeconds").value(60));
	}

	@Test
	void theListIsNewestFirstAndHasNoWaitingOrOtherUsersAlerts() throws Exception {
		this.mockMvc.perform(get(BASE).with(signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.notifications[0].title").value("third"))
			.andExpect(jsonPath("$.notifications[1].title").value("second"))
			.andExpect(jsonPath("$.notifications[2].title").value("first"))
			.andExpect(jsonPath("$.notifications.length()").value(3))
			.andExpect(jsonPath("$.hasNext").value(false));
	}

	@Test
	void theUnreadFilterKeepsOnlyUnreadAlerts() throws Exception {
		this.mockMvc.perform(get(BASE).param("unread", "true").with(signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.notifications.length()").value(2))
			.andExpect(jsonPath("$.notifications[*].title", org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem("first"))));
	}

	@Test
	void aPageSaysWhetherAMatchFollows() throws Exception {
		this.mockMvc.perform(get(BASE).param("limit", "2").with(signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.notifications.length()").value(2))
			.andExpect(jsonPath("$.hasNext").value(true));
		this.mockMvc.perform(get(BASE).param("limit", "2").param("offset", "2").with(signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.notifications.length()").value(1))
			.andExpect(jsonPath("$.notifications[0].title").value("first"))
			.andExpect(jsonPath("$.hasNext").value(false));
	}

	@Test
	void aLimitOutsideOneToHundredOrANegativeOffsetIsRefused() throws Exception {
		this.mockMvc.perform(get(BASE).param("limit", "0").with(signedIn())).andExpect(status().isBadRequest());
		this.mockMvc.perform(get(BASE).param("limit", "101").with(signedIn())).andExpect(status().isBadRequest());
		this.mockMvc.perform(get(BASE).param("offset", "-1").with(signedIn())).andExpect(status().isBadRequest());
		this.mockMvc.perform(get(BASE).param("unread", "maybe").with(signedIn())).andExpect(status().isBadRequest());
	}

	@Test
	void anAlertOfAnotherUserOrOneNotPublishedIsNotFound() throws Exception {
		this.mockMvc.perform(get(BASE + "/4").with(signedIn())).andExpect(status().isNotFound());
		this.mockMvc.perform(get(BASE + "/5").with(signedIn())).andExpect(status().isNotFound());
		this.mockMvc.perform(get(BASE + "/999").with(signedIn())).andExpect(status().isNotFound());
		this.mockMvc.perform(put(BASE + "/4").with(signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
			.content("{\"read\": true}")).andExpect(status().isNotFound());
	}

	@Test
	void readingOneDoesNotMarkItRead() throws Exception {
		this.mockMvc.perform(get(BASE + "/2").with(signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.readDate").value(org.hamcrest.Matchers.nullValue()));
		this.mockMvc.perform(get(BASE + "/2").with(signedIn())).andExpect(jsonPath("$.readDate").value(org.hamcrest.Matchers.nullValue()));
	}

	@Test
	void readKeepsTheFirstReadTimeAndUnreadClearsIt() throws Exception {
		this.mockMvc.perform(put(BASE + "/2").with(signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
			.content("{\"read\": true}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.readDate").isNotEmpty());
		this.mockMvc.perform(get(BASE + "/unread-count").with(signedIn())).andExpect(jsonPath("$.count").value(1));
		this.mockMvc.perform(put(BASE + "/1").with(signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
			.content("{\"read\": true}"))
			.andExpect(jsonPath("$.readDate").value("2026-12-01T10:05:00"));
		this.mockMvc.perform(put(BASE + "/1").with(signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
			.content("{\"read\": false}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.readDate").value(org.hamcrest.Matchers.nullValue()));
	}

	@Test
	void aReadChangeWithoutAFlagIsRefused() throws Exception {
		this.mockMvc.perform(put(BASE + "/2").with(signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isBadRequest());
	}

	private static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor signedIn() {
		return TestUsers.signedInWithId("captain@example.com", 101);
	}

	private void insert(long id, long userId, String published, String read, String title) {
		this.jdbcTemplate.update("insert into tb_user_inbox (ID, USER_ID, POST_ID, ACTOR_ID, ACTOR_KIND, CREATED_DATETIME,"
				+ " PUBLISHED_DATETIME, READ_DATETIME, TITLE, MESSAGE) values (" + id + ", " + userId + ", null, 102, 'USER',"
				+ " '2026-12-0" + id + " 09:00:00', " + published + ", " + read + ", " + title + ", 'm')");
	}

}
