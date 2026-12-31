package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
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
 * Taking a circle post back to draft (architecture-for-circle #145): the post is a draft when the change is written, so its
 * POST_UNPUBLISH row is written to the circle it is listed in, while the update itself has no circle. Post 10 is a draft by user 102
 * (see {@link CirclePostFixtures}); the test lists it in team-alpha and makes it private first.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class CirclePostUnpublishAuditTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void listPrivateDraftTen() {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 1,"
				+ " '2026-12-02 00:00:00', false)");
		this.jdbcTemplate.update("update tb_post set status = 'private' where id = 10");
	}

	@Test
	void unpublishingAListedPostIsRecordedInTheCircle() throws Exception {
		this.mockMvc.perform(put("/public/api/v1/post/draft-of-editor").with(TestUsers.signedInWithId("editor@example.com", 102))
				.with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\": \"Draft of the editor\", \"slug\": \"draft-of-editor\", \"content\": \"body 10\","
						+ " \"status\": \"draft\", \"version\": 0}"))
			.andExpect(status().isOk());
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where CIRCLE_ID = 1"
				+ " and POST_ID = 10 and ACTION = 'POST_UNPUBLISH'", Integer.class)).isOne();
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where CIRCLE_ID is null"
				+ " and POST_ID = 10 and ACTION = 'POST_UPDATE'", Integer.class)).isOne();
	}

}
