package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
 * The integrations of a post in the post API (be/apispec.yaml, PostInput.integrations) against H2. User 1 is the author of post 1101,
 * a published plain post with one ARCHITECTURE integration. Each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = """
		insert into tb_user (ID, EMAIL, PROVIDER, REGISTERED_DATE) values
		(1, 'owner@example.com', 'google', now()),
		(2, 'other@example.com', 'google', now());
		insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, PUBLISHED_DATETIME, MODIFIED_DATETIME)
		  values (1101, 'Plan', 'body', 'plan', 'post', 'publish', 1, '2020-01-01 00:00:00', '2020-01-02 00:00:00', '2020-01-02 00:00:00');
		insert into tb_post_integration (POST_ID, INTEGRATION_TYPE, CREATED_DATETIME) values
		(1101, 'ARCHITECTURE', '2020-01-03 00:00:00');
		""")
class PostIntegrationControllerTests {

	private static final String POST = "/public/api/v1/post";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void createsAPostWithItsIntegrationAndTheAuthorReadsItBack() throws Exception {
		this.mockMvc.perform(post(POST).with(TestUsers.signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\": \"Arch\", \"slug\": \"arch\", \"content\": \"c\", \"integrations\": [\"ARCHITECTURE\"]}"))
			.andExpect(status().isCreated());
		this.mockMvc.perform(get(POST + "/arch").with(TestUsers.signedIn()))
			.andExpect(jsonPath("$.integrations[0]").value("ARCHITECTURE"));
		assertThat(countOf("arch")).isEqualTo(1);
	}

	@Test
	void savingTheBodyWithoutIntegrationsKeepsTheRowAndItsTime() throws Exception {
		save("{\"version\": 0, \"title\": \"Plan\", \"slug\": \"plan\", \"content\": \"new\"}").andExpect(status().isOk());
		assertThat(countOf("plan")).isEqualTo(1);
		assertThat(connectedAt(1101)).isEqualTo(LocalDateTime.of(2020, 1, 3, 0, 0));
	}

	@Test
	void savingTheSameListKeepsTheRowAndItsTime() throws Exception {
		save("{\"version\": 0, \"title\": \"Plan\", \"slug\": \"plan\", \"content\": \"new\", \"integrations\": [\"ARCHITECTURE\"]}")
			.andExpect(status().isOk());
		assertThat(countOf("plan")).isEqualTo(1);
		assertThat(connectedAt(1101)).isEqualTo(LocalDateTime.of(2020, 1, 3, 0, 0));
	}

	@Test
	void savingAnEmptyListRemovesTheIntegration() throws Exception {
		save("{\"version\": 0, \"title\": \"Plan\", \"slug\": \"plan\", \"content\": \"new\", \"integrations\": []}")
			.andExpect(status().isOk());
		assertThat(countOf("plan")).isZero();
	}

	@ParameterizedTest
	@ValueSource(strings = { "[\"JIRA\"]", "[null]" })
	void refusesAnUnknownOrNullIntegrationWithBadRequest(String integrations) throws Exception {
		save("{\"version\": 0, \"title\": \"Plan\", \"slug\": \"plan\", \"content\": \"new\", \"integrations\": " + integrations + "}")
			.andExpect(status().isBadRequest());
		assertThat(countOf("plan")).isEqualTo(1);
	}

	@Test
	void answersNoIntegrationsToAReaderWhoMayNotUpdateTheBody() throws Exception {
		this.mockMvc.perform(get(POST + "/plan"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.integrations").doesNotExist());
	}

	@Test
	void deletingThePostRemovesItsIntegrations() throws Exception {
		this.mockMvc.perform(delete(POST + "/plan").with(TestUsers.signedIn()).with(csrf())).andExpect(status().isNoContent());
		assertThat(countOf("plan")).isZero();
	}

	@Test
	void aConflictAnswersTheLatestIntegrations() throws Exception {
		save("{\"version\": 0, \"title\": \"Plan\", \"slug\": \"plan\", \"content\": \"first\"}").andExpect(status().isOk());
		save("{\"version\": 0, \"title\": \"Plan\", \"slug\": \"plan\", \"content\": \"stale\", \"integrations\": []}")
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.integrations[0]").value("ARCHITECTURE"));
		assertThat(countOf("plan")).isEqualTo(1);
	}

	private ResultActions save(String body) throws Exception {
		return this.mockMvc.perform(put(POST + "/{slug}", "plan").with(TestUsers.signedIn()).with(csrf())
			.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private long countOf(String slug) {
		return this.jdbcTemplate.queryForObject("select count(*) from tb_post_integration i join tb_post p on p.id = i.post_id"
				+ " where p.slug = ?", Long.class, slug);
	}

	private LocalDateTime connectedAt(long postId) {
		return this.jdbcTemplate.queryForObject("select created_datetime from tb_post_integration where post_id = ?", LocalDateTime.class,
				postId);
	}

}
