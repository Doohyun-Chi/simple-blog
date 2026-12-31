package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.simpleblog.service.SocialConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Likes of the private posts a circle lists: a member who reads a post may like it, its author may like it while in the circle,
 * after leaving it, or with no circle at all, and a draft or a post nobody may read may not be liked. Post 40 is a private post of
 * the Crew editor 102 listed in circle 1; 41 a private post of the Captain 101 in no circle; 43 a draft of 102. Each test runs in a
 * rolled back transaction.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, PostLikeCircleTests.SQL })
class PostLikeCircleTests {

	static final String SQL = """
			insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME) values
			(40, 'Editor private', 'x', 'editor-private', 'post', 'private', 102, '2026-12-02 00:00:00', '2026-12-02 00:00:00'),
			(41, 'Captain private', 'x', 'captain-private', 'post', 'private', 101, '2026-12-02 00:00:00', '2026-12-02 00:00:00'),
			(43, 'Editor draft', 'x', 'editor-draft', 'post', 'draft', 102, '2026-12-02 00:00:00', '2026-12-02 00:00:00');
			insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values
			(40, 1, '2026-12-03 00:00:00', false);
			""";

	private static final String EDITOR_PRIVATE = "/public/api/v1/post/editor-private/like";

	private static final String CAPTAIN_PRIVATE = "/public/api/v1/post/captain-private/like";

	private static final String EDITOR_DRAFT = "/public/api/v1/post/editor-draft/like";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private SocialConsumer consumer;

	private static OidcLoginRequestPostProcessor editor() {
		return TestUsers.signedInWithId("editor@example.com", 102);
	}

	private static OidcLoginRequestPostProcessor reader() {
		return TestUsers.signedInWithId("reader@example.com", 103);
	}

	private static OidcLoginRequestPostProcessor outsider() {
		return TestUsers.signedInWithId("outsider@example.com", 104);
	}

	private static OidcLoginRequestPostProcessor captain() {
		return TestUsers.signedInWithId("captain@example.com", 101);
	}

	private void ask(String uri, OidcLoginRequestPostProcessor user, org.springframework.test.web.servlet.ResultMatcher expected)
			throws Exception {
		this.mockMvc.perform(post(uri).with(user).with(csrf())).andExpect(expected);
	}

	private void askAndConsume(String uri, OidcLoginRequestPostProcessor user) throws Exception {
		String body = this.mockMvc.perform(post(uri).with(user).with(csrf())).andExpect(status().isAccepted())
			.andReturn().getResponse().getContentAsString();
		assertThat((String) JsonPath.read(body, "$.issuedKey")).isNotBlank();
		while (this.consumer.consumeOnce() > 0) {
			// until the queue is empty
		}
	}

	private Integer countOf(long postId) {
		return this.jdbcTemplate.queryForObject("select SOCIAL_COUNT from tb_post_social_stat where POST_ID = ?", Integer.class, postId);
	}

	@Test
	void aMemberWithVIEWLikesAndUnlikesAPrivatePostOfTheCircleAndReadsItsLikes() throws Exception {
		askAndConsume(EDITOR_PRIVATE, reader());
		this.mockMvc.perform(get("/public/api/v1/post/editor-private/like").with(reader()))
			.andExpect(jsonPath("$.count").value(1))
			.andExpect(jsonPath("$.liked").value(true));
		this.mockMvc.perform(delete(EDITOR_PRIVATE).with(reader()).with(csrf())).andExpect(status().isAccepted());
	}

	@Test
	void theAuthorLikesAPrivatePostOfTheCircle() throws Exception {
		askAndConsume(EDITOR_PRIVATE, editor());
		assertThat(countOf(40)).isEqualTo(1);
	}

	@Test
	void theAuthorStillLikesAPostAfterLeavingTheCircle() throws Exception {
		this.jdbcTemplate.update("delete from tb_circle_member where USER_ID = 102");
		askAndConsume(EDITOR_PRIVATE, editor());
		assertThat(countOf(40)).isEqualTo(1);
	}

	@Test
	void theAuthorLikesAPrivatePostInNoCircle() throws Exception {
		askAndConsume(CAPTAIN_PRIVATE, captain());
		assertThat(countOf(41)).isEqualTo(1);
	}

	@Test
	void anotherUserGets404ForAPrivatePostInNoCircleAndAnOutsiderGets404ForACircleOne() throws Exception {
		ask(CAPTAIN_PRIVATE, reader(), status().isNotFound());
		this.mockMvc.perform(get(CAPTAIN_PRIVATE).with(reader())).andExpect(status().isNotFound());
		ask(EDITOR_PRIVATE, outsider(), status().isNotFound());
		this.mockMvc.perform(get(EDITOR_PRIVATE).with(outsider())).andExpect(status().isNotFound());
	}

	@Test
	void aDraftIs404ForItsAuthorAndCannotBeLiked() throws Exception {
		ask(EDITOR_DRAFT, editor(), status().isNotFound());
		this.mockMvc.perform(get(EDITOR_DRAFT).with(editor())).andExpect(status().isOk());
	}

	@Test
	void theLikeStaysAfterTheMemberLeavesAndAfterTheUnlink() throws Exception {
		askAndConsume(EDITOR_PRIVATE, reader());
		this.jdbcTemplate.update("delete from tb_circle_member where USER_ID = 103");
		this.mockMvc.perform(get(EDITOR_PRIVATE).with(editor())).andExpect(jsonPath("$.count").value(1));
		this.jdbcTemplate.update("delete from tb_circle_post where POST_ID = 40");
		this.mockMvc.perform(get(EDITOR_PRIVATE).with(editor())).andExpect(jsonPath("$.count").value(1));
		assertThat(countOf(40)).isEqualTo(1);
	}

}
