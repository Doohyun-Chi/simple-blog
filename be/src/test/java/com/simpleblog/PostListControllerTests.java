package com.simpleblog;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * GET /public/api/v1/posts against H2. Rows 1-3 are public posts; rows 4, 5 and 7 mention KPI too but must never be listed:
 * a draft, a private post and a page.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = """
		insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME) values
		(1, 'Old KPI', 'nothing here', 'old-kpi', 'post', 'publish', 1, '2019-12-31 15:00:00', '2019-12-31 15:00:00'),
		(2, 'New one', 'about kpi and 100% done', 'new-one', 'post', 'publish', 1, '2026-11-05 00:45:11', '2026-11-05 00:45:11'),
		(3, 'Unrelated', 'about 100 percent', 'unrelated', 'post', 'publish', 1, '2023-12-31 15:00:00', '2023-12-31 15:00:00'),
		(4, 'KPI draft', 'kpi', 'kpi-draft', 'post', 'draft', 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00'),
		(5, 'KPI private', 'kpi', 'kpi-private', 'post', 'private', 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00'),
		(7, 'KPI page', 'kpi', 'kpi-page', 'page', 'publish', 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00');
		""")
class PostListControllerTests {

	private static final String POSTS = "/public/api/v1/posts";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private void insertPostsOfTwoUsers() {
		this.jdbcTemplate.update("""
				insert into tb_user (ID, EMAIL, PROVIDER, REGISTERED_DATE) values
				(201, 'owner@example.com', 'google', now()), (202, 'other@example.com', 'google', now())""");
		this.jdbcTemplate.update("""
				insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME) values
				(21, 'KPI my draft', 'kpi', 'kpi-my-draft', 'post', 'draft', 201, '2026-11-06 00:00:00', '2026-11-06 00:00:00'),
				(22, 'KPI my private', 'kpi', 'kpi-my-private', 'post', 'private', 201, '2026-11-07 00:00:00', '2026-11-07 00:00:00'),
				(23, 'KPI their draft', 'kpi', 'kpi-their-draft', 'post', 'draft', 202, '2026-11-08 00:00:00', '2026-11-08 00:00:00'),
				(24, 'KPI my page', 'kpi', 'kpi-my-page', 'page', 'draft', 201, '2026-11-09 00:00:00', '2026-11-09 00:00:00')""");
	}

	@Test
	void ordersByThePublishDateAndByTheCreationDateOfAPostNeverPublished() throws Exception {
		this.jdbcTemplate.update("update tb_post set PUBLISHED_DATETIME = '2026-11-20 00:00:00' where ID = 1");
		this.jdbcTemplate.update("update tb_post set PUBLISHED_DATETIME = CREATED_DATETIME where ID in (2, 3)");
		insertPostsOfTwoUsers();
		this.mockMvc.perform(get(POSTS).param("query", "kpi").with(TestUsers.signedIn()))
			.andExpect(jsonPath("$.posts[*].id", contains(1, 22, 21, 2)))
			.andExpect(jsonPath("$.posts[0].date").value("2019-12-31T15:00:00"))
			.andExpect(jsonPath("$.posts[0].published").value("2026-11-20T00:00:00"))
			.andExpect(jsonPath("$.posts[1].published").value((Object) null));
	}

	@Test
	void anAnonymousVisitorDoesNotSeeUnpublishedPosts() throws Exception {
		insertPostsOfTwoUsers();
		this.mockMvc.perform(get(POSTS).param("query", "kpi"))
			.andExpect(jsonPath("$.posts[*].id", contains(2, 1)));
	}

	@Test
	void aSignedInUserAlsoSeesTheirOwnUnpublishedPostsButNotOthersOrPages() throws Exception {
		insertPostsOfTwoUsers();
		this.mockMvc.perform(get(POSTS).param("query", "kpi").with(TestUsers.signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts[*].id", contains(22, 21, 2, 1)))
			.andExpect(jsonPath("$.posts[*].status", contains("private", "draft", "publish", "publish")));
	}

	@Test
	void listsPublicPostsMatchingTitleOrContentIgnoringCaseNewestFirst() throws Exception {
		this.mockMvc.perform(get(POSTS).param("queryType", "keyword").param("query", "KpI"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts.length()").value(2))
			.andExpect(jsonPath("$.posts[0].id").value(2))
			.andExpect(jsonPath("$.posts[0].title").value("New one"))
			.andExpect(jsonPath("$.posts[0].slug").value("new-one"))
			.andExpect(jsonPath("$.posts[0].date").value("2026-11-05T00:45:11"))
			.andExpect(jsonPath("$.posts[1].id").value(1));
	}

	@Test
	void defaultsToKeywordWhenQueryTypeIsAbsent() throws Exception {
		this.mockMvc.perform(get(POSTS).param("query", "unrelated"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts.length()").value(1))
			.andExpect(jsonPath("$.posts[0].id").value(3));
	}

	/** Spring treats an empty parameter value like an absent one and applies the default. */
	@Test
	void defaultsToKeywordWhenQueryTypeIsEmpty() throws Exception {
		this.mockMvc.perform(get(POSTS).param("queryType", "").param("query", "unrelated"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts[0].id").value(3));
	}

	@Test
	void matchesLikeWildcardsLiterally() throws Exception {
		this.mockMvc.perform(get(POSTS).param("query", "100%"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts.length()").value(1))
			.andExpect(jsonPath("$.posts[0].id").value(2));
	}

	@Test
	void answersAnEmptyListWhenNothingMatches() throws Exception {
		this.mockMvc.perform(get(POSTS).param("query", "no such text"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts.length()").value(0));
	}

	@Test
	void listsEveryPublicPostNewestFirstWhenQueryIsAbsent() throws Exception {
		this.mockMvc.perform(get(POSTS))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts.length()").value(3))
			.andExpect(jsonPath("$.posts[0].id").value(2))
			.andExpect(jsonPath("$.posts[1].id").value(3))
			.andExpect(jsonPath("$.posts[2].id").value(1));
	}

	@Test
	void keepsTheNewestPostsWhenLimited() throws Exception {
		this.mockMvc.perform(get(POSTS).param("limit", "2"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts.length()").value(2))
			.andExpect(jsonPath("$.posts[0].id").value(2))
			.andExpect(jsonPath("$.posts[1].id").value(3));
	}

	@Test
	void limitsASearchToo() throws Exception {
		this.mockMvc.perform(get(POSTS).param("query", "kpi").param("limit", "1"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts.length()").value(1))
			.andExpect(jsonPath("$.posts[0].id").value(2));
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "-1", "101", "abc", "1.5" })
	void rejectsALimitOutsideTheSpec(String limit) throws Exception {
		this.mockMvc.perform(get(POSTS).param("limit", limit)).andExpect(status().isBadRequest());
	}

	@Test
	void tellsWhetherAnotherPostFollowsTheLimitedList() throws Exception {
		this.mockMvc.perform(get(POSTS).param("limit", "2"))
			.andExpect(jsonPath("$.hasNext").value(true));
		this.mockMvc.perform(get(POSTS).param("limit", "3"))
			.andExpect(jsonPath("$.hasNext").value(false));
		this.mockMvc.perform(get(POSTS)).andExpect(jsonPath("$.hasNext").value(false));
	}

	@Test
	void skipsTheNewestPostsByTheOffset() throws Exception {
		this.mockMvc.perform(get(POSTS).param("limit", "1").param("offset", "1"))
			.andExpect(jsonPath("$.posts.length()").value(1))
			.andExpect(jsonPath("$.posts[0].id").value(3))
			.andExpect(jsonPath("$.hasNext").value(true));
		this.mockMvc.perform(get(POSTS).param("limit", "2").param("offset", "2"))
			.andExpect(jsonPath("$.posts.length()").value(1))
			.andExpect(jsonPath("$.posts[0].id").value(1))
			.andExpect(jsonPath("$.hasNext").value(false));
		this.mockMvc.perform(get(POSTS).param("offset", "1"))
			.andExpect(jsonPath("$.posts.length()").value(2));
	}

	@Test
	void listsNoCardDataByDefault() throws Exception {
		this.mockMvc.perform(get(POSTS).param("limit", "1"))
			.andExpect(jsonPath("$.posts[0].thumbnail").doesNotExist())
			.andExpect(jsonPath("$.posts[0].excerpt").doesNotExist());
	}

	@Test
	void addsAThumbnailAndAnExcerptInTheCardView() throws Exception {
		this.jdbcTemplate.update("""
				insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME,
				 THUMBNAIL_URL, POST_SUMMARY) values
				(31, 'With image', 'Hello **world** ![pic](/public/api/v1/media/pic) end', 'with-image', 'post', 'publish', 1,
				 '2026-12-01 00:00:00', '2026-12-01 00:00:00', '/public/api/v1/media/pic', 'Hello world end')""");
		this.jdbcTemplate.update("update tb_post set POST_SUMMARY = 'about kpi and 100% done' where ID = 2");
		this.mockMvc.perform(get(POSTS).param("view", "card").param("limit", "2").param("offset", "0"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts[0].id").value(31))
			.andExpect(jsonPath("$.posts[0].thumbnail").value("http://localhost/public/api/v1/media/pic"))
			.andExpect(jsonPath("$.posts[0].excerpt").value("Hello world end"))
			.andExpect(jsonPath("$.posts[1].id").value(2))
			.andExpect(jsonPath("$.posts[1].thumbnail").doesNotExist())
			.andExpect(jsonPath("$.posts[1].excerpt").value("about kpi and 100% done"))
			.andExpect(jsonPath("$.hasNext").value(true));
	}

	@ParameterizedTest
	@ValueSource(strings = { "-1", "abc", "1.5" })
	void rejectsAnOffsetOutsideTheSpec(String offset) throws Exception {
		this.mockMvc.perform(get(POSTS).param("offset", offset)).andExpect(status().isBadRequest());
	}

	@ParameterizedTest
	@ValueSource(strings = { "CARD", "grid" })
	void rejectsAViewOutsideTheSpec(String view) throws Exception {
		this.mockMvc.perform(get(POSTS).param("view", view)).andExpect(status().isBadRequest());
	}

	@Test
	void listsOnlyTheSignedInUsersOwnPostsWithTheScopeMine() throws Exception {
		insertPostsOfTwoUsers();
		this.mockMvc.perform(get(POSTS).param("scope", "mine").with(TestUsers.signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts[*].id", contains(22, 21)))
			.andExpect(jsonPath("$.hasNext").value(false));
	}

	@Test
	void ordersTheScopeMineByTheModificationDateNotByThePublishOrCreationDate() throws Exception {
		insertPostsOfTwoUsers();
		this.jdbcTemplate.update("update tb_post set MODIFIED_DATETIME = '2026-12-01 00:00:00' where ID = 21");
		this.mockMvc.perform(get(POSTS).param("scope", "mine").with(TestUsers.signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts[*].id", contains(21, 22)));
	}

	@Test
	void listsNothingForAnAnonymousVisitorWithTheScopeMine() throws Exception {
		insertPostsOfTwoUsers();
		this.mockMvc.perform(get(POSTS).param("scope", "mine"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts").isEmpty());
	}

	@Test
	void listsTheSameAsWithoutAScopeWithTheScopeAll() throws Exception {
		insertPostsOfTwoUsers();
		this.mockMvc.perform(get(POSTS).param("query", "kpi").param("scope", "all").with(TestUsers.signedIn()))
			.andExpect(jsonPath("$.posts[*].id", contains(22, 21, 2, 1)));
	}

	@ParameterizedTest
	@ValueSource(strings = { "MINE", "others" })
	void rejectsAScopeOutsideTheSpec(String scope) throws Exception {
		this.mockMvc.perform(get(POSTS).param("scope", scope)).andExpect(status().isBadRequest());
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "   " })
	void rejectsABlankQuery(String query) throws Exception {
		this.mockMvc.perform(get(POSTS).param("query", query)).andExpect(status().isBadRequest());
	}

	@ParameterizedTest
	@ValueSource(strings = { "KEYWORD", "Tag", "title" })
	void rejectsAQueryTypeOutsideTheSpec(String queryType) throws Exception {
		this.mockMvc.perform(get(POSTS).param("queryType", queryType).param("query", "kpi"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void tellsWhichPostsTheSignedInVisitorLikes() throws Exception {
		this.jdbcTemplate.update("""
				insert into tb_post_social (POST_ID, USER_ID, ISSUED_KEY, IS_VALID, REQUESTED_DATETIME) values
				(1, 101, 'k1', true, '2026-11-01 00:00:00'), (2, 101, 'k2', false, '2026-11-01 00:00:00'),
				(2, 202, 'k3', true, '2026-11-01 00:00:00')""");
		for (String view : new String[] { "list", "card" }) {
			this.mockMvc.perform(get(POSTS).param("view", view).param("query", "kpi").with(TestUsers.signedInWithId("me@example.com", 101)))
				.andExpect(jsonPath("$.posts[*].id", contains(2, 1)))
				.andExpect(jsonPath("$.posts[0].liked").value(false))
				.andExpect(jsonPath("$.posts[1].liked").value(true));
			this.mockMvc.perform(get(POSTS).param("view", view).param("query", "kpi"))
				.andExpect(jsonPath("$.posts[1].liked").value(false));
		}
	}

	@Test
	void givesEachPostItsAuthorsNickAndItsLikesInBothViews() throws Exception {
		this.jdbcTemplate.update("update tb_post set AUTHOR_NICK = 'Chi' where ID = 2");
		this.jdbcTemplate.update("insert into tb_post_social_stat (POST_ID, SOCIAL_COUNT) values (2, 12)");
		for (String view : new String[] { "list", "card" }) {
			this.mockMvc.perform(get(POSTS).param("view", view).param("query", "kpi"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.posts[*].id", contains(2, 1)))
				.andExpect(jsonPath("$.posts[0].author").value("Chi"))
				.andExpect(jsonPath("$.posts[0].likes").value(12))
				.andExpect(jsonPath("$.posts[1].author").value((Object) null))
				.andExpect(jsonPath("$.posts[1].likes").value(0));
		}
	}

}
