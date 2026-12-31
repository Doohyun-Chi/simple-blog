package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Publishing a post to a circle, the circle's post list and unlinking, against H2 with {@link CircleFixtures} and
 * {@link CirclePostFixtures}. Each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class CirclePostControllerTests {

	private static final String POSTS = "/public/api/v1/circles/team-alpha/posts";

	private static final String BETA_POSTS = "/public/api/v1/circles/team-beta/posts";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	private static OidcLoginRequestPostProcessor captain() {
		return TestUsers.signedInWithId("captain@example.com", 101);
	}

	private static OidcLoginRequestPostProcessor editor() {
		return TestUsers.signedInWithId("editor@example.com", 102);
	}

	private static OidcLoginRequestPostProcessor reader() {
		return TestUsers.signedInWithId("reader@example.com", 103);
	}

	private static OidcLoginRequestPostProcessor outsider() {
		return TestUsers.signedInWithId("outsider@example.com", 104);
	}

	@BeforeEach
	void setUp() {
		this.jdbcTemplate.update("delete from tb_circle_post");
	}

	@Test
	void publishesADraftAsPrivateAndLinksItToTheCircle() throws Exception {
		publish(POSTS, editor(), 10)
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").value(10))
			.andExpect(jsonPath("$.canEdit").value(true))
			.andExpect(jsonPath("$.status").value("private"));
		assertThat(statusOf(10)).isEqualTo("private");
		assertThat(linksOf(10)).containsExactly(1L);
	}

	@Test
	void linksOnePostToSeveralCircles() throws Exception {
		publish(POSTS, editor(), 10).andExpect(status().isCreated());
		publish(BETA_POSTS, editor(), 10).andExpect(status().isCreated());
		assertThat(linksOf(10)).containsExactlyInAnyOrder(1L, 2L);
	}

	@Test
	void answersAPublishedPostWith409AndChangesNothing() throws Exception {
		publish(POSTS, editor(), 11).andExpect(status().isConflict());
		assertThat(statusOf(11)).isEqualTo("publish");
		assertThat(linksOf(11)).isEmpty();
	}

	@Test
	void answersASecondPublishToTheSameCircleWith409() throws Exception {
		publish(POSTS, editor(), 10).andExpect(status().isCreated());
		publish(POSTS, editor(), 10).andExpect(status().isConflict());
		assertThat(linksOf(10)).containsExactly(1L);
	}

	@Test
	void answersAMemberWithoutPublishWith403AndChangesNothing() throws Exception {
		publish(POSTS, reader(), 14).andExpect(status().isForbidden());
		assertThat(statusOf(14)).isEqualTo("draft");
		assertThat(linksOf(14)).isEmpty();
	}

	@Test
	void answersANonMemberWith404() throws Exception {
		publish(POSTS, outsider(), 15).andExpect(status().isNotFound());
		assertThat(statusOf(15)).isEqualTo("draft");
	}

	@Test
	void answersAPostOfAnotherAuthorAPageOrAnUnknownIdWith404() throws Exception {
		publish(POSTS, editor(), 13).andExpect(status().isNotFound());
		publish(POSTS, editor(), 12).andExpect(status().isNotFound());
		publish(POSTS, editor(), 999).andExpect(status().isNotFound());
		assertThat(linksOf(13)).isEmpty();
	}

	@Test
	void answersAMissingPostIdWith400() throws Exception {
		this.mockMvc.perform(post(POSTS).with(editor()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void listsThePublishedAndThePrivatePostsToAMemberWithView() throws Exception {
		publish(POSTS, editor(), 10).andExpect(status().isCreated());
		this.jdbcTemplate.update("update tb_post set status = 'publish', published_datetime = '2026-12-04 00:00:00' where id = 11");
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (11, 1,"
				+ " '2026-12-03 00:00:00', false)");
		this.mockMvc.perform(get(POSTS).with(reader()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts[*].id", org.hamcrest.Matchers.containsInAnyOrder(10, 11)))
			.andExpect(jsonPath("$.posts[0].id").value(11))
			.andExpect(jsonPath("$.hasNext").value(false));
	}

	@Test
	void pagesTheListWithLimitAndOffset() throws Exception {
		publish(POSTS, editor(), 10).andExpect(status().isCreated());
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (11, 1,"
				+ " '2026-12-03 00:00:00', false)");
		this.mockMvc.perform(get(POSTS + "?limit=1").with(captain()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts.length()").value(1))
			.andExpect(jsonPath("$.hasNext").value(true));
		this.mockMvc.perform(get(POSTS + "?limit=1&offset=1").with(captain()))
			.andExpect(jsonPath("$.posts[0].id").value(10))
			.andExpect(jsonPath("$.hasNext").value(false));
	}

	@Test
	void answersTheListWith401ForAVisitorAnd404ForANonMember() throws Exception {
		this.mockMvc.perform(get(POSTS)).andExpect(status().isUnauthorized());
		this.mockMvc.perform(get(POSTS).with(outsider())).andExpect(status().isNotFound());
	}

	@Test
	void unlinksTheAuthorsPostAndMakesItADraftWhenNoLinkRemains() throws Exception {
		publish(POSTS, editor(), 10).andExpect(status().isCreated());
		this.mockMvc.perform(delete(POSTS + "/10").with(editor()).with(csrf())).andExpect(status().isNoContent());
		assertThat(statusOf(10)).isEqualTo("draft");
		assertThat(linksOf(10)).isEmpty();
	}

	@Test
	void keepsThePostPrivateWhileAnotherCircleStillListsIt() throws Exception {
		publish(POSTS, editor(), 10).andExpect(status().isCreated());
		publish(BETA_POSTS, editor(), 10).andExpect(status().isCreated());
		this.mockMvc.perform(delete(POSTS + "/10").with(editor()).with(csrf())).andExpect(status().isNoContent());
		assertThat(statusOf(10)).isEqualTo("private");
		assertThat(linksOf(10)).containsExactly(2L);
	}

	@Test
	void letsAPublishHolderUnlinkAPostOfAnotherAuthor() throws Exception {
		publish(POSTS, editor(), 10).andExpect(status().isCreated());
		this.mockMvc.perform(delete(POSTS + "/10").with(captain()).with(csrf())).andExpect(status().isNoContent());
		assertThat(linksOf(10)).isEmpty();
	}

	@Test
	void refusesAMemberWhoIsNeitherTheAuthorNorAPublishHolderWith403() throws Exception {
		publish(POSTS, editor(), 10).andExpect(status().isCreated());
		this.mockMvc.perform(delete(POSTS + "/10").with(reader()).with(csrf())).andExpect(status().isForbidden());
		assertThat(linksOf(10)).containsExactly(1L);
	}

	@Test
	void answersAnUnlinkedPostOrANonMemberWith404() throws Exception {
		this.mockMvc.perform(delete(POSTS + "/10").with(editor()).with(csrf())).andExpect(status().isNotFound());
		publish(POSTS, editor(), 10).andExpect(status().isCreated());
		this.mockMvc.perform(delete(POSTS + "/10").with(outsider()).with(csrf())).andExpect(status().isNotFound());
	}

	@Test
	void returnsTheThumbnailAndTheExcerptOfTheCardsForTheCardView() throws Exception {
		publish(POSTS, editor(), 10).andExpect(status().isCreated());
		this.entityManager.flush();
		this.jdbcTemplate.update("update tb_post set thumbnail_url = '/img/a.png', post_summary = 'the summary' where id = 10");
		this.mockMvc.perform(get(POSTS + "?view=card").with(captain()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts[0].id").value(10))
			.andExpect(jsonPath("$.posts[0].excerpt").value("the summary"))
			.andExpect(jsonPath("$.posts[0].thumbnail").value(org.hamcrest.Matchers.endsWith("/img/a.png")));
		this.mockMvc.perform(get(POSTS + "?view=card").with(outsider())).andExpect(status().isNotFound());
	}

	@Test
	void leavesTheCardDataOutOfTheDefaultView() throws Exception {
		publish(POSTS, editor(), 10).andExpect(status().isCreated());
		this.entityManager.flush();
		this.jdbcTemplate.update("update tb_post set thumbnail_url = '/img/a.png', post_summary = 'the summary' where id = 10");
		this.mockMvc.perform(get(POSTS).with(captain()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts[0].excerpt").doesNotExist())
			.andExpect(jsonPath("$.posts[0].thumbnail").doesNotExist());
	}

	@Test
	void answersAViewOtherThanListOrCardWith400() throws Exception {
		this.mockMvc.perform(get(POSTS + "?view=grid").with(captain())).andExpect(status().isBadRequest());
	}

	private org.springframework.test.web.servlet.ResultActions publish(String uri, OidcLoginRequestPostProcessor user, long postId)
			throws Exception {
		return this.mockMvc.perform(post(uri).with(user).with(csrf()).contentType(MediaType.APPLICATION_JSON)
			.content("{\"postId\": " + postId + "}"));
	}

	private String statusOf(long postId) {
		this.entityManager.flush();
		return this.jdbcTemplate.queryForObject("select status from tb_post where id = ?", String.class, postId);
	}

	private java.util.List<Long> linksOf(long postId) {
		return this.jdbcTemplate.queryForList("select circle_id from tb_circle_post where post_id = ? order by circle_id", Long.class,
				postId);
	}

}
