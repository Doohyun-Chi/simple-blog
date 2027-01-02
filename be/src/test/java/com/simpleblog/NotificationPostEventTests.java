package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.simpleblog.dto.ChangeEvent.CirclePostShared;
import com.simpleblog.dto.ChangeEvent.PostBodyChanged;
import com.simpleblog.service.CirclePostSharedProcessor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Which post saves are published and how many alerts a share makes, through the real API (architecture-for-notification, Event
 * Generation, #5 and #9). The events are recorded; the share events are then given to the processor, as the dispatcher would. Fixtures:
 * team-alpha with the Captain 101, the EDITOR 102 and the READER 103; post 13 {@code draft-of-captain} is the Captain's. Each test runs
 * in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@RecordApplicationEvents
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class NotificationPostEventTests {

	private static final String POSTS = "/public/api/v1/post";

	private static final String CAPTAIN_SLUG = "draft-of-captain";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private CirclePostSharedProcessor circlePostShared;

	@Autowired
	private ApplicationEvents events;

	@Test
	void aSaveThatChangesOnlyTheStatusPublishesNoBodyChange() throws Exception {
		save(CAPTAIN_SLUG, "Draft of the captain", "body 13", "publish");
		assertThat(this.events.stream(PostBodyChanged.class).count()).isZero();
	}

	@Test
	void aSaveThatChangesTheTitlePublishesABodyChange() throws Exception {
		save(CAPTAIN_SLUG, "Renamed captain draft", "body 13", "draft");
		assertThat(this.events.stream(PostBodyChanged.class).count()).isOne();
	}

	@Test
	void aPostCreatedPrivateInACircleIsSharedOnce() throws Exception {
		create("created-private", "\"circleSlug\": \"team-alpha\", \"status\": \"private\"");
		assertThat(this.events.stream(CirclePostShared.class).count()).isOne();
	}

	@Test
	void publishBackToDraftAndPublishAgainGivesNoSecondAlert() throws Exception {
		create("round-trip", "\"circleSlug\": \"team-alpha\", \"status\": \"private\"");
		for (CirclePostShared shared : this.events.stream(CirclePostShared.class).toList()) {
			this.circlePostShared.process(shared);
		}
		long afterFirstShare = alertsToMembers();
		assertThat(afterFirstShare).isPositive();

		save("round-trip", "T", "body", "draft");
		save("round-trip", "T", "body", "private");
		assertThat(this.events.stream(CirclePostShared.class).count()).isEqualTo(2);
		for (CirclePostShared shared : this.events.stream(CirclePostShared.class).toList()) {
			this.circlePostShared.process(shared);
		}
		assertThat(alertsToMembers()).isEqualTo(afterFirstShare);
	}

	private long alertsToMembers() {
		return this.jdbcTemplate.queryForObject("select count(*) from tb_user_inbox where user_id in (102, 103)", Long.class);
	}

	private void create(String slug, String extra) throws Exception {
		this.mockMvc.perform(post(POSTS).with(TestUsers.signedInWithId("captain@example.com", 101)).with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"title\": \"T\", \"slug\": \"" + slug + "\", \"content\": \"body\", " + extra + "}"))
			.andExpect(status().isCreated());
	}

	private void save(String slug, String title, String content, String statusValue) throws Exception {
		Long version = this.jdbcTemplate.queryForObject("select version from tb_post where slug = ?", Long.class, slug);
		this.mockMvc.perform(put(POSTS + "/{slug}", slug).with(TestUsers.signedInWithId("captain@example.com", 101)).with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"version\": " + version + ", \"title\": \"" + title + "\", \"slug\": \"" + slug + "\", \"content\": \""
					+ content + "\", \"status\": \"" + statusValue + "\"}"))
			.andExpect(status().isOk());
	}

}
