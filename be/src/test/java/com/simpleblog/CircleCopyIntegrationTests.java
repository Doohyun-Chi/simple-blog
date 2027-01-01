package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/**
 * The integrations through a circle copy and a circle move, end to end (architecture-for-decision-records, D-4): the copy carries the
 * ARCHITECTURE integration and the source keeps it; a move keeps it. Post 30 of {@link CirclePostCopyTests} is the Captain's draft in
 * team-alpha. Each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL, CirclePostCopyTests.SQL })
class CircleCopyIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void connectPostThirtyToArchitecture() {
		this.jdbcTemplate.update("insert into tb_post_integration (POST_ID, INTEGRATION_TYPE, CREATED_DATETIME)"
				+ " values (30, 'ARCHITECTURE', '2026-12-05 00:00:00')");
	}

	@Test
	void aCopyCarriesTheIntegrationAndTheSourceKeepsIt() throws Exception {
		this.mockMvc.perform(post("/public/api/v1/post/source-in-alpha/copies").with(captain()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"circleSlug\": \"team-beta\", \"slug\": \"copy-integrated\", \"includeComments\": false}"))
			.andExpect(status().isCreated());
		Long copyId = this.jdbcTemplate.queryForObject("select ID from tb_post where SLUG = 'copy-integrated'", Long.class);
		assertThat(countOf(copyId)).isEqualTo(1);
		assertThat(countOf(30L)).isEqualTo(1);
	}

	@Test
	void aMoveKeepsTheIntegration() throws Exception {
		this.mockMvc.perform(put("/public/api/v1/post/source-in-alpha/circle").with(captain()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"circleSlug\": \"team-beta\", \"includeComments\": false, \"version\": 0}"))
			.andExpect(status().isOk());
		assertThat(countOf(30L)).isEqualTo(1);
	}

	private static OidcLoginRequestPostProcessor captain() {
		return TestUsers.signedInWithId("captain@example.com", 101);
	}

	private long countOf(Long postId) {
		return this.jdbcTemplate.queryForObject("select count(*) from tb_post_integration where post_id = ?", Long.class, postId);
	}

}
