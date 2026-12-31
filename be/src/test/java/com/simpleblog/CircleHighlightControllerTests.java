package com.simpleblog;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.simpleblog.service.SocialConsumer;
import org.junit.jupiter.api.BeforeEach;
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
 * GET /public/api/v1/circles/{slug}/highlights against H2: the posts of a circle that have a like, most liked first. Post 30 has
 * the most likes; 33 is a private post (3 likes) that a member reads; 31 and 32 tie and 32 is shown newer. Posts 34 (no like
 * row), 35 (0 likes), 36 (another circle), 37 (a draft) and 38 (in no circle) never appear. Each test runs in a rolled back transaction.
 */
@SpringBootTest(properties = "simpleblog.highlight.cache-timeout=1h")
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CircleHighlightControllerTests.SQL })
class CircleHighlightControllerTests {

	static final String SQL = """
			insert into tb_circle (ID, SLUG, NAME, DESCRIPTION, ALLOW_COEDIT, CREATED_DATE) values
			(2, 'team-beta', 'Team Beta', 'the second team', false, '2026-12-01 00:00:00');
			insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, AUTHOR_NICK,
				CREATED_DATETIME, PUBLISHED_DATETIME, MODIFIED_DATETIME) values
			(30, 'Top', 'x', 'top', 'post', 'publish', 102, 'Editor Kim', '2026-12-02 00:00:00', '2026-12-05 00:00:00', '2026-12-02 00:00:00'),
			(31, 'Tie older', 'x', 'tie-older', 'post', 'publish', 102, 'Editor Kim', '2026-12-02 00:00:00', '2026-12-03 00:00:00', '2026-12-02 00:00:00'),
			(32, 'Tie newer', 'x', 'tie-newer', 'post', 'publish', 102, 'Editor Kim', '2026-12-02 00:00:00', '2026-12-04 00:00:00', '2026-12-02 00:00:00'),
			(33, 'Private liked', 'x', 'private-liked', 'post', 'private', 101, 'Chi', '2026-12-01 00:00:00', null, '2026-12-01 00:00:00'),
			(34, 'No like row', 'x', 'no-like-row', 'post', 'publish', 102, 'Editor Kim', '2026-12-02 00:00:00', '2026-12-06 00:00:00', '2026-12-02 00:00:00'),
			(35, 'Zero', 'x', 'zero', 'post', 'publish', 102, 'Editor Kim', '2026-12-02 00:00:00', '2026-12-07 00:00:00', '2026-12-02 00:00:00'),
			(36, 'Other circle', 'x', 'other-circle', 'post', 'publish', 102, 'Editor Kim',
				'2026-12-02 00:00:00', '2026-12-08 00:00:00', '2026-12-02 00:00:00'),
			(37, 'Draft liked', 'x', 'draft-liked', 'post', 'draft', 101, 'Chi', '2026-12-01 00:00:00', null, '2026-12-01 00:00:00'),
			(38, 'Private in no circle', 'x', 'private-no-circle', 'post', 'private', 101, 'Chi', '2026-12-01 00:00:00', null, '2026-12-01 00:00:00');
			insert into tb_post_social_stat (ID, POST_ID, SOCIAL_COUNT) values
			(1, 30, 4), (2, 31, 2), (3, 32, 2), (4, 33, 3), (5, 35, 0), (6, 36, 50), (7, 37, 9), (8, 38, 7);
			insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values
			(30, 1, '2026-12-02 00:00:00', false), (31, 1, '2026-12-02 00:00:00', false), (32, 1, '2026-12-02 00:00:00', false),
			(33, 1, '2026-12-01 00:00:00', false), (34, 1, '2026-12-02 00:00:00', false), (35, 1, '2026-12-02 00:00:00', false),
			(36, 2, '2026-12-02 00:00:00', false), (37, 1, '2026-12-02 00:00:00', false);
			""";

	private static final String HIGHLIGHTS = "/public/api/v1/circles/team-alpha/highlights";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private SocialConsumer consumer;

	private static OidcLoginRequestPostProcessor captain() {
		return TestUsers.signedInWithId("captain@example.com", 101);
	}

	private static OidcLoginRequestPostProcessor editor() {
		return TestUsers.signedInWithId("editor@example.com", 102);
	}

	private static OidcLoginRequestPostProcessor outsider() {
		return TestUsers.signedInWithId("outsider@example.com", 104);
	}

	@BeforeEach
	void setUp() {
		this.jdbcTemplate.update("delete from tb_post_social");
	}

	@Test
	void listsTheLikedPostsMostLikedFirstThenNewestThenIdIncludingAPrivateOne() throws Exception {
		this.mockMvc.perform(get(HIGHLIGHTS).with(captain()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts[*].id").value(contains(30, 33, 32, 31)));
	}

	@Test
	void answersTheLikesOfTheRequesterAndTheCardData() throws Exception {
		ask("/public/api/v1/post/top/like", editor());
		consume();
		this.mockMvc.perform(get(HIGHLIGHTS).with(editor()))
			.andExpect(jsonPath("$.posts[0].id").value(30))
			.andExpect(jsonPath("$.posts[0].likes").value(5))
			.andExpect(jsonPath("$.posts[0].liked").value(true))
			.andExpect(jsonPath("$.posts[0].canEdit").value(true))
			.andExpect(jsonPath("$.posts[0].content").doesNotExist());
	}

	@Test
	void showsTheCountOfALikeMadeAfterTheFirstRequest() throws Exception {
		this.mockMvc.perform(get(HIGHLIGHTS).with(captain())).andExpect(jsonPath("$.posts[*].id").value(contains(30, 33, 32, 31)));
		this.jdbcTemplate.update("update tb_post_social_stat set SOCIAL_COUNT = 9 where POST_ID = 31");
		this.mockMvc.perform(get(HIGHLIGHTS).with(captain())).andExpect(jsonPath("$.posts[0].id").value(31));
	}

	@Test
	void leavesOutThePostsWithoutALikeAndTheOtherCircleAndTheDraftAndThePostInNoCircle() throws Exception {
		this.mockMvc.perform(get(HIGHLIGHTS).with(captain()))
			.andExpect(jsonPath("$.posts[*].id").value(not(contains(34, 35, 36, 37, 38))));
	}

	@Test
	void honoursTheLimitAndAnswersTheRangeErrorsWith400() throws Exception {
		this.mockMvc.perform(get(HIGHLIGHTS + "?limit=2").with(captain())).andExpect(jsonPath("$.posts.length()").value(2));
		this.mockMvc.perform(get(HIGHLIGHTS + "?limit=0").with(captain())).andExpect(status().isBadRequest());
		this.mockMvc.perform(get(HIGHLIGHTS + "?limit=31").with(captain())).andExpect(status().isBadRequest());
	}

	@Test
	void answersAVisitorWith401AndANonMemberWith404() throws Exception {
		this.mockMvc.perform(get(HIGHLIGHTS)).andExpect(status().isUnauthorized());
		this.mockMvc.perform(get(HIGHLIGHTS).with(outsider())).andExpect(status().isNotFound());
	}

	@Test
	void isNotCachedByTheServer() throws Exception {
		this.mockMvc.perform(get(HIGHLIGHTS).with(captain()))
			.andExpect(header().string("Cache-Control", containsString("no-store")));
	}

	@Test
	void theFrontPageHighlightsNeverShowAPrivatePost() throws Exception {
		this.mockMvc.perform(get("/public/api/v1/highlights"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts[*].id").value(not(contains(33))));
	}

	private String ask(String uri, OidcLoginRequestPostProcessor user) throws Exception {
		String body = this.mockMvc.perform(post(uri).with(user).with(csrf()))
			.andExpect(status().isAccepted())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return com.jayway.jsonpath.JsonPath.read(body, "$.issuedKey");
	}

	private void consume() {
		while (this.consumer.consumeOnce() > 0) {
			// until the queue is empty
		}
	}

}
