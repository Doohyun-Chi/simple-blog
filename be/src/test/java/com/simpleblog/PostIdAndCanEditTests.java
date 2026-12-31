package com.simpleblog;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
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
 * The id of a post in its body answers, and canEdit of a summary: true for the requester who wrote the post, false otherwise and for a
 * visitor. Against H2 with {@link CircleFixtures} and {@link CirclePostFixtures}; each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class PostIdAndCanEditTests {

	private static final String POSTS = "/public/api/v1/posts";

	private static final String CIRCLE_POSTS = "/public/api/v1/circles/team-alpha/posts";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void listPostTen() {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 1,"
				+ " '2026-12-02 00:00:00', false)");
		this.jdbcTemplate.update("update tb_post set status = 'private' where id = 10");
	}

	@Test
	void answersTheIdOfAReadPost() throws Exception {
		this.mockMvc.perform(get("/public/api/v1/post/published-of-editor"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(11));
	}

	@Test
	void answersTheIdOfAnUpdatedPost() throws Exception {
		this.mockMvc.perform(put("/public/api/v1/post/draft-of-outsider").with(TestUsers.signedInWithId("outsider@example.com", 104))
			.with(csrf()).contentType(MediaType.APPLICATION_JSON)
			.content("{\"title\": \"Renamed\", \"slug\": \"draft-of-outsider\", \"content\": \"body 15\", \"version\": 0}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(15));
	}

	@Test
	void answersTheIdOfACreatedPost() throws Exception {
		this.mockMvc.perform(post("/public/api/v1/post").with(TestUsers.signedInWithId("outsider@example.com", 104)).with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"title\": \"New\", \"slug\": \"new-post\", \"content\": \"body\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").value(greaterThan(0)));
	}

	@Test
	void marksTheRequestersOwnPostInTheList() throws Exception {
		this.mockMvc.perform(get(POSTS + "?limit=20").with(TestUsers.signedInWithId("editor@example.com", 102)))
			.andExpect(jsonPath("$.posts[?(@.id == 11)].canEdit").value(contains(true)));
		this.mockMvc.perform(get(POSTS + "?limit=20").with(TestUsers.signedInWithId("captain@example.com", 101)))
			.andExpect(jsonPath("$.posts[?(@.id == 11)].canEdit").value(contains(false)));
		this.mockMvc.perform(get(POSTS + "?limit=20"))
			.andExpect(jsonPath("$.posts[?(@.id == 11)].canEdit").value(contains(false)));
	}

	@Test
	void marksTheRequestersOwnPostInTheCircleList() throws Exception {
		this.mockMvc.perform(get(CIRCLE_POSTS).with(TestUsers.signedInWithId("editor@example.com", 102)))
			.andExpect(jsonPath("$.posts[?(@.id == 10)].canEdit").value(contains(true)));
		this.mockMvc.perform(get(CIRCLE_POSTS).with(TestUsers.signedInWithId("reader@example.com", 103)))
			.andExpect(jsonPath("$.posts[?(@.id == 10)].canEdit").value(contains(false)));
	}

}
