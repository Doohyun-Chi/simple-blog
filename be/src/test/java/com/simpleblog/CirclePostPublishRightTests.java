package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * The rules of moving a circle post to private and back, and of creating one private (architecture-for-circle #140, #145): publishing
 * needs PUBLISH in every circle the post is linked to (an author who has left one is refused); a post in several circles cannot go back
 * to draft; a post created private answers with the version the row has. Post 10 is a draft by user 102 (see {@link CirclePostFixtures}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class CirclePostPublishRightTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	@Test
	void publishingWithoutPublishRightIsRefused() throws Exception {
		link(1);
		this.jdbcTemplate.update("update tb_post set AUTHOR_ID = 103 where ID = 10");
		send(103, "reader@example.com", "private", 0).andExpect(status().isForbidden());
	}

	@Test
	void publishingAfterLeavingTheCircleIsRefused() throws Exception {
		link(1);
		this.jdbcTemplate.update("delete from tb_circle_member where USER_ID = 102");
		send(102, "editor@example.com", "private", 0).andExpect(status().isForbidden());
		assertThat(this.jdbcTemplate.queryForObject("select STATUS from tb_post where ID = 10", String.class)).isEqualTo("draft");
	}

	@Test
	void aPostInSeveralCirclesCannotGoBackToDraft() throws Exception {
		link(1);
		link(2);
		this.jdbcTemplate.update("update tb_post set STATUS = 'private' where ID = 10");
		send(102, "editor@example.com", "draft", 0).andExpect(status().isConflict());
		assertThat(this.jdbcTemplate.queryForObject("select STATUS from tb_post where ID = 10", String.class)).isEqualTo("private");
	}

	@Test
	void aPostCreatedPrivateAnswersWithTheVersionTheRowHas() throws Exception {
		String body = this.mockMvc.perform(post("/public/api/v1/post").with(TestUsers.signedInWithId("captain@example.com", 101))
				.with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\": \"N\", \"slug\": \"n-private\", \"content\": \"b\", \"circleSlug\": \"team-alpha\","
					+ " \"status\": \"private\"}"))
			.andReturn().getResponse().getContentAsString();
		this.entityManager.flush();
		int stored = this.jdbcTemplate.queryForObject("select VERSION from tb_post where SLUG = 'n-private'", Integer.class);
		assertThat(body).contains("\"version\":" + stored);
	}

	private void link(int circle) {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, ?,"
				+ " '2026-12-02 00:00:00', false)", circle);
	}

	private ResultActions send(long userId, String mail, String status, int version) throws Exception {
		return this.mockMvc.perform(put("/public/api/v1/post/draft-of-editor").with(TestUsers.signedInWithId(mail, userId)).with(csrf())
			.contentType(MediaType.APPLICATION_JSON).content("{\"title\": \"Draft of the editor\", \"slug\": \"draft-of-editor\","
				+ " \"content\": \"body 10\", \"status\": \"" + status + "\", \"version\": " + version + "}"));
	}

}
