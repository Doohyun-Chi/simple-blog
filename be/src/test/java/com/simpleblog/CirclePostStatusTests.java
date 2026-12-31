package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * The status of a post listed in a circle, changed by PUT /post. A body that carries a status is refused with 409 and nothing is
 * saved; the status changes once the post is unlinked from every circle. Against H2 with {@link CircleFixtures} and
 * {@link CirclePostFixtures}; each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class CirclePostStatusTests {

	private static final String UPDATE = "/public/api/v1/post/draft-of-editor";

	private static final String POSTS = "/public/api/v1/circles/team-alpha/posts";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	@BeforeEach
	void listPostTen() {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 1,"
				+ " '2026-12-02 00:00:00', false)");
		this.jdbcTemplate.update("update tb_post set status = 'private' where id = 10");
	}

	@Test
	void refusesPublishOfAListedPostWith409AndSavesNothing() throws Exception {
		this.mockMvc.perform(update(", \"status\": \"publish\"", "Changed title", 0L))
			.andExpect(status().isConflict());
		assertThat(titleOf(10)).isEqualTo("Draft of the editor");
		assertThat(statusOf(10)).isEqualTo("private");
	}

	/** A listed post goes back to draft with its link kept (architecture-for-circle #140). */
	@Test
	void aListedPostGoesBackToDraftAndKeepsItsLink() throws Exception {
		this.mockMvc.perform(update(", \"status\": \"draft\"", "Changed title", 0L))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("draft"));
		assertThat(statusOf(10)).isEqualTo("draft");
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_circle_post where POST_ID = 10", Integer.class)).isOne();
	}

	@Test
	void answersAnUnknownStatusOfAListedPostWith400AndSavesNothing() throws Exception {
		this.mockMvc.perform(update(", \"status\": \"bogus\"", "Changed title", 0L))
			.andExpect(status().isBadRequest());
		assertThat(titleOf(10)).isEqualTo("Draft of the editor");
	}

	@Test
	void updatesTitleAndContentOfAListedPostAndKeepsItPrivate() throws Exception {
		this.mockMvc.perform(update("", "Changed title", 0L))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("private"));
		assertThat(titleOf(10)).isEqualTo("Changed title");
		assertThat(statusOf(10)).isEqualTo("private");
	}

	@Test
	void changesTheStatusOnceThePostIsUnlinkedFromEveryCircle() throws Exception {
		this.mockMvc.perform(delete(POSTS + "/10").with(TestUsers.signedInWithId("editor@example.com", 102)).with(csrf()))
			.andExpect(status().isNoContent());
		this.entityManager.flush();
		long version = this.jdbcTemplate.queryForObject("select version from tb_post where id = 10", Long.class);
		this.mockMvc.perform(update(", \"status\": \"publish\"", "Changed title", version))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("publish"));
		assertThat(statusOf(10)).isEqualTo("publish");
	}

	@Test
	void answersANonAuthorWith403BeforeTheStatusCheck() throws Exception {
		this.mockMvc.perform(update(", \"status\": \"publish\"", "Changed title", 0L)
			.with(TestUsers.signedInWithId("outsider@example.com", 104)))
			.andExpect(status().isForbidden());
		assertThat(statusOf(10)).isEqualTo("private");
	}

	/** An update of post 10 by its author (102) with this version; {@code statusPart} is an extra JSON member, or empty. */
	private MockHttpServletRequestBuilder update(String statusPart, String title, long version) {
		return put(UPDATE).with(TestUsers.signedInWithId("editor@example.com", 102)).with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"title\": \"" + title + "\", \"slug\": \"draft-of-editor\", \"content\": \"body 10\", \"version\": " + version
					+ statusPart + "}");
	}

	private String titleOf(long postId) {
		return this.jdbcTemplate.queryForObject("select title from tb_post where id = ?", String.class, postId);
	}

	private String statusOf(long postId) {
		return this.jdbcTemplate.queryForObject("select status from tb_post where id = ?", String.class, postId);
	}

}
