package com.simpleblog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * The circle post list shows the requester's own drafts marked as drafts, and never another author's (architecture-for-circle #141,
 * #145). Post 13 is a draft by the Captain (101) and post 10 a draft by the editor (102), both listed in team-alpha.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class CircleListDraftTests {

	private static final String POSTS = "/public/api/v1/circles/team-alpha/posts";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void listBothDrafts() {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 1,"
				+ " '2026-12-02 00:00:00', false), (13, 1, '2026-12-02 00:00:00', false)");
	}

	@Test
	void theAuthorSeesTheirOwnDraftAsADraft() throws Exception {
		this.mockMvc.perform(get(POSTS).param("limit", "10").with(TestUsers.signedInWithId("captain@example.com", 101)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts[?(@.slug == 'draft-of-captain')].status").value("draft"))
			.andExpect(jsonPath("$.posts[?(@.slug == 'draft-of-editor')]").isEmpty());
	}

	@Test
	void anotherMemberSeesNoDraftOfAnotherAuthor() throws Exception {
		this.mockMvc.perform(get(POSTS).param("limit", "10").with(TestUsers.signedInWithId("reader@example.com", 103)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts[?(@.slug == 'draft-of-captain')]").isEmpty())
			.andExpect(jsonPath("$.posts[?(@.slug == 'draft-of-editor')]").isEmpty());
	}

}
