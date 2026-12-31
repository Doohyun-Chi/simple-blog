package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * Moving a post to another circle (architecture-for-circle, movePost): the result is a draft of the target circle, the threads stay
 * only with includeComments true, and a refused move changes nothing. Against H2 with {@link CircleFixtures} and
 * {@link CirclePostFixtures}; each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL, CirclePostMoveTests.SQL })
class CirclePostMoveTests {

	/**
	 * Post 20 is a draft of the Captain in team-alpha, listed at 2026-12-05 with a comment made on 2026-12-06, after the listing; 21 is
	 * published; 22 is a draft in no circle.
	 */
	static final String SQL = """
			insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME, VERSION) values
			(20, 'Moving', 'body <a href="https://x.example/comment/key-20">text</a> end', 'moving', 'post', 'draft', 101,
				'2026-12-05 00:00:00', '2026-12-05 00:00:00', 0),
			(21, 'Published', 'body 21', 'published-mine', 'post', 'publish', 101, '2026-12-05 00:00:00', '2026-12-05 00:00:00', 0),
			(22, 'Loose', 'body 22', 'loose-draft', 'post', 'draft', 101, '2026-12-05 00:00:00', '2026-12-05 00:00:00', 0);
			insert into tb_circle_post (ID, POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values
			(20, 20, 1, '2026-12-05 00:00:00', false);
			insert into tb_post_inline_comment (ID, POST_ID, PARENT_ID, ANCHOR_KEY, ANCHOR_TEXT, AUTHOR_KIND, AUTHOR_ID, COMMENT, RESOLVED,
				CREATED_DATETIME) values
			(20, 20, null, 'key-20', 'text', 'USER', 101, 'a comment', false, '2026-12-06 00:00:00');
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void aDraftMovesToTheTargetCircleKeepsItsSlugAndIsRecordedInBoth() throws Exception {
		move(captain(), "moving", "\"circleSlug\": \"team-beta\", \"includeComments\": false, \"version\": 0")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("draft"))
			.andExpect(jsonPath("$.slug").value("moving"));
		assertThat(circlesOf("moving")).containsExactly(2L);
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where POST_ID = 20 and ACTION = 'POST_MOVE'",
				Integer.class)).isEqualTo(2);
	}

	@Test
	void aMoveWithCommentsKeepsTheThreadsAndTheirLinks() throws Exception {
		move(captain(), "moving", "\"circleSlug\": \"team-beta\", \"includeComments\": true, \"version\": 0").andExpect(status().isOk());
		this.mockMvc.perform(get("/public/api/v1/post/moving/comments").with(captain()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.threads.length()").value(1));
		assertThat(this.jdbcTemplate.queryForObject("select ANCHOR_KEY from tb_post_inline_comment where ID = 20", String.class))
			.isEqualTo("key-20");
	}

	@Test
	void aMoveWithoutCommentsHidesThemAndUnwrapsTheirLinks() throws Exception {
		move(captain(), "moving", "\"circleSlug\": \"team-beta\", \"includeComments\": false, \"version\": 0").andExpect(status().isOk());
		this.mockMvc.perform(get("/public/api/v1/post/moving/comments").with(captain()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.threads.length()").value(0));
		assertThat(this.jdbcTemplate.queryForObject("select ANCHOR_KEY from tb_post_inline_comment where ID = 20", String.class)).isNull();
		assertThat(this.jdbcTemplate.queryForObject("select CONTENT from tb_post where ID = 20", String.class))
			.doesNotContain("<a href").contains("text");
	}

	@Test
	void aRefusedMoveChangesNothing() throws Exception {
		move(captain(), "published-mine", "\"circleSlug\": \"team-beta\", \"includeComments\": false, \"version\": 0")
			.andExpect(status().isConflict());
		move(captain(), "moving", "\"circleSlug\": \"team-beta\", \"includeComments\": false, \"version\": 7")
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.version").value(0));
		move(captain(), "moving", "\"circleSlug\": \"team-alpha\", \"includeComments\": false, \"version\": 0").andExpect(status().isConflict());
		move(captain(), "loose-draft", "\"circleSlug\": \"team-beta\", \"includeComments\": true, \"version\": 0")
			.andExpect(status().isBadRequest());
		move(captain(), "moving", "\"circleSlug\": \"no-such-team\", \"includeComments\": false, \"version\": 0").andExpect(status().isNotFound());
		move(captain(), "draft-of-editor", "\"circleSlug\": \"team-beta\", \"includeComments\": false, \"version\": 0")
			.andExpect(status().isNotFound());
		move(captain(), "published-of-editor", "\"circleSlug\": \"team-beta\", \"includeComments\": false, \"version\": 0")
			.andExpect(status().isForbidden());
		move(reader(), "draft-of-reader", "\"circleSlug\": \"team-alpha\", \"includeComments\": false, \"version\": 0")
			.andExpect(status().isForbidden());
		assertThat(circlesOf("moving")).containsExactly(1L);
		assertThat(this.jdbcTemplate.queryForObject("select VERSION from tb_post where SLUG = 'moving'", Long.class)).isZero();
	}

	@Test
	void aPrivatePostMovedOutOfACircleIsNoLongerSeenByItsMembers() throws Exception {
		this.jdbcTemplate.update("update tb_post set STATUS = 'private' where SLUG = 'moving'");
		this.mockMvc.perform(get("/public/api/v1/post/moving").with(crew())).andExpect(status().isOk());
		move(captain(), "moving", "\"circleSlug\": \"team-beta\", \"includeComments\": false, \"version\": 0").andExpect(status().isOk());
		this.mockMvc.perform(get("/public/api/v1/post/moving").with(crew())).andExpect(status().isNotFound());
	}

	@Test
	void anAuthorWhoLeftTheOldCircleMayMoveThePostToAnotherWithPublish() throws Exception {
		this.jdbcTemplate.update("delete from tb_circle_member where CIRCLE_ID = 1 and USER_ID = 101");
		move(captain(), "moving", "\"circleSlug\": \"team-beta\", \"includeComments\": false, \"version\": 0").andExpect(status().isOk());
		assertThat(circlesOf("moving")).containsExactly(2L);
	}

	@Test
	void hiddenCommentsStayHiddenThroughASecondMoveWithComments() throws Exception {
		move(captain(), "moving", "\"circleSlug\": \"team-beta\", \"includeComments\": false, \"version\": 0").andExpect(status().isOk());
		Long version = this.jdbcTemplate.queryForObject("select VERSION from tb_post where SLUG = 'moving'", Long.class);
		move(captain(), "moving", "\"circleSlug\": \"team-alpha\", \"includeComments\": true, \"version\": " + version)
			.andExpect(status().isOk());
		this.mockMvc.perform(get("/public/api/v1/post/moving/comments").with(captain()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.threads.length()").value(0));
	}

	private ResultActions move(OidcLoginRequestPostProcessor user, String slug, String body) throws Exception {
		return this.mockMvc.perform(put("/public/api/v1/post/" + slug + "/circle").with(user).with(csrf())
			.contentType(MediaType.APPLICATION_JSON).content("{" + body + "}"));
	}

	private List<Long> circlesOf(String slug) {
		return this.jdbcTemplate.queryForList("select CIRCLE_ID from tb_circle_post where POST_ID = "
				+ "(select ID from tb_post where SLUG = ?)", Long.class, slug);
	}

	private static OidcLoginRequestPostProcessor captain() {
		return TestUsers.signedInWithId("captain@example.com", 101);
	}

	private static OidcLoginRequestPostProcessor crew() {
		return TestUsers.signedInWithId("editor@example.com", 102);
	}

	private static OidcLoginRequestPostProcessor reader() {
		return TestUsers.signedInWithId("reader@example.com", 103);
	}

}
