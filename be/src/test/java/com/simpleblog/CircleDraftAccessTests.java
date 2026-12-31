package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
 * A draft of a circle is its author's only (architecture-for-circle #141): a Captain and a co-editor who hold the rights of the circle
 * are answered 404 for it, for its body, its update and its comments, and a Captain cannot unlink it. Post 10 is a draft by user 102,
 * listed in team-alpha with co-editing allowed, see {@link CircleFixtures} and {@link CirclePostFixtures}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class CircleDraftAccessTests {

	private static final String BODY = "/public/api/v1/post/draft-of-editor";

	private static final String COMMENTS = BODY + "/comments";

	private static final String UNLINK = "/public/api/v1/circles/team-alpha/posts/10";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void listDraftTenWithCoEditing() {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 1,"
				+ " '2026-12-02 00:00:00', true)");
		this.jdbcTemplate.update("update tb_circle_member set PERMISSION_GROUP = 'EDITOR' where USER_ID = 103");
	}

	@Test
	void aCaptainOpensNoLinkedDraftOfAnotherAuthor() throws Exception {
		this.mockMvc.perform(get(BODY).with(TestUsers.signedInWithId("captain@example.com", 101)))
			.andExpect(status().isNotFound());
		this.mockMvc.perform(get(COMMENTS).with(TestUsers.signedInWithId("captain@example.com", 101)))
			.andExpect(status().isNotFound());
	}

	@Test
	void aCaptainCannotUpdateOrUnlinkALinkedDraftOfAnotherAuthor() throws Exception {
		this.mockMvc.perform(put(BODY).with(TestUsers.signedInWithId("captain@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\": \"Changed\", \"slug\": \"draft-of-editor\", \"content\": \"body 10\", \"version\": 0}"))
			.andExpect(status().isNotFound());
		this.mockMvc.perform(delete(UNLINK).with(TestUsers.signedInWithId("captain@example.com", 101)).with(csrf()))
			.andExpect(status().isNotFound());
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_circle_post where POST_ID = 10", Integer.class)).isOne();
	}

	@Test
	void aCoEditorOpensNoLinkedDraftOfAnotherAuthor() throws Exception {
		this.mockMvc.perform(get(BODY).with(TestUsers.signedInWithId("reader@example.com", 103)))
			.andExpect(status().isNotFound());
		this.mockMvc.perform(get(COMMENTS).with(TestUsers.signedInWithId("reader@example.com", 103)))
			.andExpect(status().isNotFound());
	}

	@Test
	void aCoEditorCannotUpdateALinkedDraftOfAnotherAuthor() throws Exception {
		this.mockMvc.perform(put(BODY).with(TestUsers.signedInWithId("reader@example.com", 103)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"content\": \"edited\", \"slug\": \"draft-of-editor\", \"title\": \"Draft of the editor\", \"version\": 0}"))
			.andExpect(status().isNotFound());
	}

	@Test
	void theAuthorOpensTheLinkedDraft() throws Exception {
		this.mockMvc.perform(get(BODY).with(TestUsers.signedInWithId("editor@example.com", 102)))
			.andExpect(status().isOk());
	}

}
