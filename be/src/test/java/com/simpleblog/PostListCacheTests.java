package com.simpleblog;

import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * The post list an anonymous visitor gets without a query is cached until a post changes. A row added behind the app's back
 * shows whether a request read the table again. Searches, signed-in visitors and likes are read fresh.
 */
@SpringBootTest(properties = "simpleblog.post-list.cache-timeout=1h")
@AutoConfigureMockMvc
@Sql(statements = """
		delete from tb_post_social_stat;
		delete from tb_post;
		delete from tb_user;
		insert into tb_user (ID, EMAIL, PROVIDER, REGISTERED_DATE) values (1, 'owner@example.com', 'google', now());
		insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME) values
		(1, 'KPI', 'kpi', 'kpi', 'post', 'publish', 1, '2026-11-05 00:45:11', '2026-11-05 00:45:11');
		""")
class PostListCacheTests {

	private static final String POSTS = "/public/api/v1/posts";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private CacheManager cacheManager;

	@BeforeEach
	void startWithAnEmptyCache() {
		this.cacheManager.getCache("postList").clear();
	}

	/** These tests commit, so they leave no rows behind for the tests that roll back. */
	@AfterEach
	void removeCommittedRows() {
		this.jdbcTemplate.update("delete from tb_post_social_stat");
		this.jdbcTemplate.update("delete from tb_post");
		this.jdbcTemplate.update("delete from tb_user");
	}

	private void addPostBehindTheAppsBack() {
		this.jdbcTemplate.update("""
				insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME) values
				(2, 'KPI later', 'kpi', 'kpi-later', 'post', 'publish', 1, '2026-11-06 00:00:00', '2026-11-06 00:00:00')""");
	}

	private void expectIds(MockHttpServletRequestBuilder request, Integer... ids) throws Exception {
		this.mockMvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.posts[*].id", contains(ids)));
	}

	@Test
	void keepsTheListOfAnAnonymousVisitorWithoutAQuery() throws Exception {
		expectIds(get(POSTS).param("limit", "10"), 1);
		addPostBehindTheAppsBack();
		expectIds(get(POSTS).param("limit", "10"), 1);
		expectIds(get(POSTS).param("limit", "5"), 2, 1);
		expectIds(get(POSTS).param("limit", "10").param("view", "card"), 2, 1);
	}

	@Test
	void readsASearchAndASignedInVisitorFresh() throws Exception {
		expectIds(get(POSTS).param("query", "kpi"), 1);
		expectIds(get(POSTS).with(TestUsers.signedIn()), 1);
		addPostBehindTheAppsBack();
		expectIds(get(POSTS).param("query", "kpi"), 2, 1);
		expectIds(get(POSTS).with(TestUsers.signedIn()), 2, 1);
	}

	@Test
	void readsTheLikesFresh() throws Exception {
		this.mockMvc.perform(get(POSTS)).andExpect(jsonPath("$.posts[0].likes").value(0));
		this.jdbcTemplate.update("insert into tb_post_social_stat (POST_ID, SOCIAL_COUNT) values (1, 3)");
		this.mockMvc.perform(get(POSTS)).andExpect(jsonPath("$.posts[0].likes").value(3));
	}

	@Test
	void readsTheTableAgainOnceAPostIsCreated() throws Exception {
		expectIds(get(POSTS), 1);
		addPostBehindTheAppsBack();
		this.mockMvc.perform(post("/public/api/v1/post").with(TestUsers.signedIn()).with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"title\": \"Draft\", \"slug\": \"draft\", \"content\": \"c\"}")).andExpect(status().isCreated());
		expectIds(get(POSTS), 2, 1);
	}

}
