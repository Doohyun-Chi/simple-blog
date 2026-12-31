package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * A save keeps the comment links of the body to the shown comments only (architecture-for-circle, comments): a link to a comment made
 * before the post was listed goes, and its anchor is detached. Against H2 with {@link CircleFixtures}; each test runs in a transaction
 * that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CircleCommentKeepTests.SQL })
class CircleCommentKeepTests {

	/** Post 40 is a draft of the Captain listed in team-alpha at 2026-12-05; its comment key-new was made after that, key-old before. */
	static final String SQL = """
			insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME, VERSION) values
			(40, 'Kept', 'body', 'kept-post', 'post', 'draft', 101, '2026-12-05 00:00:00', '2026-12-05 00:00:00', 0);
			insert into tb_circle_post (ID, POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (40, 40, 1, '2026-12-05 00:00:00', false);
			insert into tb_post_inline_comment (ID, POST_ID, PARENT_ID, ANCHOR_KEY, ANCHOR_TEXT, AUTHOR_KIND, AUTHOR_ID, COMMENT, RESOLVED,
				CREATED_DATETIME) values
			(40, 40, null, 'key-new', 'new', 'USER', 101, 'shown', false, '2026-12-06 00:00:00'),
			(41, 40, null, 'key-old', 'old', 'USER', 101, 'hidden', false, '2026-12-01 00:00:00');
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void aSaveDropsTheLinkToAHiddenCommentAndKeepsTheShownOne() throws Exception {
		String content = "body <a href=\\\"https://x.example/comment/key-new\\\">new</a> and <a href=\\\"https://x.example/comment/key-old\\\">old</a>";
		this.mockMvc.perform(put("/public/api/v1/post/kept-post").with(TestUsers.signedInWithId("captain@example.com", 101)).with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"title\": \"Kept\", \"slug\": \"kept-post\", \"content\": \"" + content + "\", \"version\": 0}"))
			.andExpect(status().isOk());
		String saved = this.jdbcTemplate.queryForObject("select CONTENT from tb_post where ID = 40", String.class);
		assertThat(saved).contains("key-new").doesNotContain("key-old");
		assertThat(this.jdbcTemplate.queryForObject("select ANCHOR_KEY from tb_post_inline_comment where ID = 41", String.class)).isNull();
		assertThat(this.jdbcTemplate.queryForObject("select ANCHOR_KEY from tb_post_inline_comment where ID = 40", String.class))
			.isEqualTo("key-new");
	}

}
