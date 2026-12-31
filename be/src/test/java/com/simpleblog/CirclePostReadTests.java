package com.simpleblog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reading a private post listed in a circle, and the public tag count, which counts published posts only. Against H2 with
 * {@link CircleFixtures} and {@link CirclePostFixtures}; each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class CirclePostReadTests {

	private static final String READ = "/public/api/v1/post/draft-of-editor";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void setUp() {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 1,"
				+ " '2026-12-02 00:00:00', false)");
		this.jdbcTemplate.update("update tb_post set status = 'private' where id = 10");
	}

	@Test
	void letsAViewMemberOfTheListingCircleReadThePrivatePost() throws Exception {
		this.mockMvc.perform(get(READ).with(TestUsers.signedInWithId("reader@example.com", 103)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value("Draft of the editor"));
	}

	@Test
	void hidesThePrivatePostFromAVisitorAndFromANonMember() throws Exception {
		this.mockMvc.perform(get(READ)).andExpect(status().isNotFound());
		this.mockMvc.perform(get(READ).with(TestUsers.signedInWithId("outsider@example.com", 104)))
			.andExpect(status().isNotFound());
	}

	@Test
	void hidesThePrivatePostFromAMemberOfAnotherCircleOnly() throws Exception {
		this.jdbcTemplate.update("insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE)"
				+ " values (9, 2, 105, 'CREW', 'READER', '', '2026-12-05 00:00:00')");
		this.mockMvc.perform(get(READ).with(TestUsers.signedInWithId("newbie@example.com", 105)))
			.andExpect(status().isNotFound());
	}

	@Test
	void keepsTheReadOfTheAuthorAsBefore() throws Exception {
		this.mockMvc.perform(get(READ).with(TestUsers.signedInWithId("editor@example.com", 102)))
			.andExpect(status().isOk());
	}

	@Test
	void countsOnlyThePublishedPostsInThePublicTagList() throws Exception {
		this.jdbcTemplate.update("insert into tb_hashtag (ID, TAG_WORD, TAG_KEY, REF_COUNT, CREATED_DATETIME)"
				+ " values (1, 'Alpha', 'alpha', 2, '2026-12-01 00:00:00')");
		this.jdbcTemplate.update("insert into tb_hashtag_ref (TAG_ID, POST_ID) values (1, 10), (1, 11)");
		this.mockMvc.perform(get("/public/api/v1/hashtags"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.hashtags[0].word").value("Alpha"))
			.andExpect(jsonPath("$.hashtags[0].count").value(1));
	}

}
