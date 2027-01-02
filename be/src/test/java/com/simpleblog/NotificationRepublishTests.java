package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.simpleblog.dto.ChangeActor;
import com.simpleblog.dto.ChangeEvent.CirclePostShared;
import com.simpleblog.entity.AuthorKind;
import com.simpleblog.service.CirclePostSharedProcessor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Who is told that a post is shown in a circle, when it is shown again after a move (architecture-for-notification, Event Generation).
 * The posts are written and moved through the real endpoints, so the audit rows are the real ones; the processor then runs on the event
 * the service raises. Team alpha is circle 1 with the Reader 103 (VIEW), team beta is circle 2 with the EDITOR 102 (VIEW); the Captain
 * 101 is the actor and is never told.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class NotificationRepublishTests {

	private static final ChangeActor CAPTAIN = new ChangeActor(101, AuthorKind.USER);

	private static final String ALPHA = "team-alpha";

	private static final String BETA = "team-beta";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private CirclePostSharedProcessor shared;

	@Test
	void aPostCreatedPrivateInAlphaIsNotToldAgainAfterAMoveAwayAndBack() throws Exception {
		create("private-alpha", ALPHA, "private");
		announce(1, "private-alpha");
		assertThat(countOf(103, "private-alpha")).isOne();
		move("private-alpha", BETA);
		move("private-alpha", ALPHA);
		publish("private-alpha");
		announce(1, "private-alpha");
		assertThat(countOf(103, "private-alpha")).isOne();
	}

	@Test
	void aPostPublishedInAlphaIsNotToldAgainAfterAMoveAwayAndBack() throws Exception {
		create("published-alpha", ALPHA, "draft");
		publish("published-alpha");
		announce(1, "published-alpha");
		assertThat(countOf(103, "published-alpha")).isOne();
		move("published-alpha", BETA);
		move("published-alpha", ALPHA);
		publish("published-alpha");
		announce(1, "published-alpha");
		assertThat(countOf(103, "published-alpha")).isOne();
	}

	@Test
	void aPostFirstShownInBetaAfterAMoveIsTold() throws Exception {
		create("first-beta", ALPHA, "private");
		move("first-beta", BETA);
		publish("first-beta");
		announce(2, "first-beta");
		assertThat(countOf(102, "first-beta")).isOne();
	}

	@Test
	void aDraftMovedAwayAndBackThatWasNeverShownIsToldOnceItIsPublished() throws Exception {
		create("never-shown", ALPHA, "draft");
		move("never-shown", BETA);
		move("never-shown", ALPHA);
		publish("never-shown");
		announce(1, "never-shown");
		assertThat(countOf(103, "never-shown")).isOne();
	}

	/** The event the service raises when the post is shown in the circle; the processor writes the alerts. */
	private void announce(long circleId, String slug) {
		this.shared.process(new CirclePostShared(circleId, postIdOf(slug), CAPTAIN));
	}

	private void create(String slug, String circleSlug, String status) throws Exception {
		this.mockMvc.perform(post("/public/api/v1/post").with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\": \"New\", \"slug\": \"" + slug + "\", \"content\": \"body\", \"circleSlug\": \"" + circleSlug
						+ "\", \"status\": \"" + status + "\"}"))
			.andExpect(status().isCreated());
	}

	private void move(String slug, String circleSlug) throws Exception {
		this.mockMvc.perform(put("/public/api/v1/post/" + slug + "/circle").with(captain()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"circleSlug\": \"" + circleSlug + "\", \"includeComments\": false, \"version\": " + versionOf(slug) + "}"))
			.andExpect(status().isOk());
	}

	/** The publish of a post is its status set to private, in its circle: the circle members are told of it. */
	private void publish(String slug) throws Exception {
		this.mockMvc.perform(put("/public/api/v1/post/" + slug).with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\": \"New\", \"slug\": \"" + slug + "\", \"content\": \"body\", \"version\": " + versionOf(slug)
						+ ", \"status\": \"private\"}"))
			.andExpect(status().isOk());
	}

	private long countOf(long userId, String slug) {
		return this.jdbcTemplate.queryForObject("select count(*) from tb_user_inbox where user_id = ? and post_id = ?", Long.class,
				userId, postIdOf(slug));
	}

	private long postIdOf(String slug) {
		return this.jdbcTemplate.queryForObject("select ID from tb_post where SLUG = ?", Long.class, slug);
	}

	private long versionOf(String slug) {
		return this.jdbcTemplate.queryForObject("select VERSION from tb_post where SLUG = ?", Long.class, slug);
	}

	private static OidcLoginRequestPostProcessor captain() {
		return TestUsers.signedInWithId("captain@example.com", 101);
	}

}
