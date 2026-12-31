package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
 * Copying a post to a circle (architecture-for-circle, createPostCopy): a new draft of the target circle, the source unchanged, the
 * comments copied under new keys only with includeComments true. Against H2 with {@link CircleFixtures} and {@link CirclePostFixtures};
 * each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL, CirclePostCopyTests.SQL })
class CirclePostCopyTests {

	/**
	 * Post 30 is a draft of the Captain listed in team-alpha at 2026-12-05, with a root comment made on 2026-12-06 and a reply to it;
	 * 31 is a published post of the Captain in no circle.
	 */
	static final String SQL = """
			insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME, VERSION) values
			(30, 'Source', 'body <a href="https://x.example/comment/key-30">text</a> end', 'source-in-alpha', 'post', 'draft', 101,
				'2026-12-05 00:00:00', '2026-12-05 00:00:00', 0),
			(31, 'Free', 'body 31', 'free-published', 'post', 'publish', 101, '2026-12-05 00:00:00', '2026-12-05 00:00:00', 0);
			insert into tb_circle_post (ID, POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (30, 30, 1, '2026-12-05 00:00:00', false);
			insert into tb_post_inline_comment (ID, POST_ID, PARENT_ID, ANCHOR_KEY, ANCHOR_TEXT, AUTHOR_KIND, AUTHOR_ID, COMMENT, RESOLVED,
				CREATED_DATETIME) values
			(30, 30, null, 'key-30', 'text', 'USER', 101, 'a root', true, '2026-12-06 00:00:00'),
			(31, 30, 30, null, null, 'USER', 102, 'a reply', false, '2026-12-07 00:00:00'),
			(32, 30, null, null, null, 'USER', 102, 'a note on the whole post', false, '2026-12-08 00:00:00');
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void aPostOfNoCircleIsCopiedAsADraftAndTheSourceIsUnchanged() throws Exception {
		copy(captain(), "free-published", "\"circleSlug\": \"team-beta\", \"slug\": \"copy-one\", \"includeComments\": false")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("draft"))
			.andExpect(jsonPath("$.slug").value("copy-one"));
		assertThat(this.jdbcTemplate.queryForObject("select CIRCLE_ID from tb_circle_post where POST_ID = "
				+ "(select ID from tb_post where SLUG = 'copy-one')", Long.class)).isEqualTo(2L);
		assertThat(this.jdbcTemplate.queryForObject("select STATUS from tb_post where SLUG = 'free-published'", String.class))
			.isEqualTo("publish");
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where CIRCLE_ID = 2 and ACTION = 'POST_COPY'"
				+ " and POST_ID = (select ID from tb_post where SLUG = 'copy-one')", Integer.class)).isOne();
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where ACTION = 'POST_COPY'"
				+ " and POST_ID = 31", Integer.class)).isZero();
	}

	@Test
	void aCopyWithCommentsCarriesTheThreadUnderNewKeysAndLeavesTheSourcesAlone() throws Exception {
		copy(captain(), "source-in-alpha", "\"circleSlug\": \"team-beta\", \"slug\": \"copy-two\", \"includeComments\": true")
			.andExpect(status().isCreated());
		Long copyId = this.jdbcTemplate.queryForObject("select ID from tb_post where SLUG = 'copy-two'", Long.class);
		List<String> keys = this.jdbcTemplate.queryForList("select ANCHOR_KEY from tb_post_inline_comment where POST_ID = ? "
				+ "and ANCHOR_KEY is not null", String.class, copyId);
		assertThat(keys).hasSize(1).doesNotContain("key-30");
		assertThat(this.jdbcTemplate.queryForObject("select CONTENT from tb_post where ID = ?", String.class, copyId)).contains(keys.get(0));
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_post_inline_comment where POST_ID = ?", Integer.class,
				copyId)).isEqualTo(3);
		assertThat(this.jdbcTemplate.queryForObject("select ANCHOR_KEY from tb_post_inline_comment where ID = 30", String.class))
			.isEqualTo("key-30");
	}

	@Test
	void aCopyShowsTheSameThreadsAsTheSourceToItsMembers() throws Exception {
		copy(captain(), "source-in-alpha", "\"circleSlug\": \"team-beta\", \"slug\": \"copy-shown\", \"includeComments\": true")
			.andExpect(status().isCreated());
		this.mockMvc.perform(get("/public/api/v1/post/copy-shown/comments").with(captain()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.threads.length()").value(2));
		assertThat(this.jdbcTemplate.queryForObject("select CIRCLE_ID from tb_circle_post where POST_ID = "
				+ "(select ID from tb_post where SLUG = 'copy-shown')", Long.class)).isEqualTo(2L);
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where CIRCLE_ID = 1 and POST_ID = 30"
				+ " and ACTION = 'POST_COPY'", Integer.class)).isOne();
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where CIRCLE_ID = 2 and ACTION = 'POST_COPY'"
				+ " and POST_ID = (select ID from tb_post where SLUG = 'copy-shown')", Integer.class)).isOne();
	}

	@Test
	void aRefusedCopyCreatesNothing() throws Exception {
		copy(captain(), "free-published", "\"circleSlug\": \"team-beta\", \"slug\": \"copy-three\", \"includeComments\": true")
			.andExpect(status().isBadRequest());
		copy(captain(), "source-in-alpha", "\"circleSlug\": \"team-alpha\", \"slug\": \"copy-four\", \"includeComments\": false")
			.andExpect(status().isConflict());
		copy(captain(), "free-published", "\"circleSlug\": \"team-beta\", \"slug\": \"draft-of-editor\", \"includeComments\": false")
			.andExpect(status().isConflict());
		copy(captain(), "free-published", "\"circleSlug\": \"team-beta\", \"slug\": \"bad slug!\", \"includeComments\": false")
			.andExpect(status().isBadRequest());
		copy(captain(), "published-of-editor", "\"circleSlug\": \"team-beta\", \"slug\": \"copy-five\", \"includeComments\": false")
			.andExpect(status().isForbidden());
		copy(captain(), "free-published", "\"circleSlug\": \"no-such-team\", \"slug\": \"copy-six\", \"includeComments\": false")
			.andExpect(status().isNotFound());
		copy(reader(), "draft-of-reader", "\"circleSlug\": \"team-alpha\", \"slug\": \"copy-seven\", \"includeComments\": false")
			.andExpect(status().isForbidden());
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_post where SLUG like 'copy-%'", Integer.class)).isZero();
	}

	private ResultActions copy(OidcLoginRequestPostProcessor user, String slug, String body) throws Exception {
		return this.mockMvc.perform(post("/public/api/v1/post/" + slug + "/copies").with(user).with(csrf())
			.contentType(MediaType.APPLICATION_JSON).content("{" + body + "}"));
	}

	private static OidcLoginRequestPostProcessor captain() {
		return TestUsers.signedInWithId("captain@example.com", 101);
	}

	private static OidcLoginRequestPostProcessor reader() {
		return TestUsers.signedInWithId("reader@example.com", 103);
	}

}
