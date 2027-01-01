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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * The integrations of a post linked to a circle: only its author may change them, so the Captain 101 and a co-editor 105 who holds EDIT
 * are refused a change, and may save the body when the list is left out or equal to the stored one. Post 10 of the circle fixtures
 * (see CircleCoeditTests) carries an ARCHITECTURE integration. Each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class CircleIntegrationTests {

	private static final String POST = "/public/api/v1/post/draft-of-editor";

	private static final String TITLE = "Draft of the editor";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void linkPostTenToTeamBetaWithCoedit() {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 2,"
				+ " '2026-12-02 00:00:00', true)");
		this.jdbcTemplate.update("update tb_post set status = 'private' where id = 10");
		this.jdbcTemplate.update("insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE)"
				+ " values (91, 2, 105, 'CREW', 'READER', 'EDIT', '2026-12-02 00:00:00')");
		this.jdbcTemplate.update("insert into tb_post_integration (POST_ID, INTEGRATION_TYPE, CREATED_DATETIME)"
				+ " values (10, 'ARCHITECTURE', '2026-12-02 00:00:00')");
	}

	@Test
	void theCaptainMayNotRemoveTheIntegrations() throws Exception {
		saveAs(101, "[]").andExpect(status().isForbidden());
		assertThat(countOfIntegrations()).isEqualTo(1);
	}

	@Test
	void aCoEditorMayNotRemoveTheIntegrations() throws Exception {
		saveAs(105, "[]").andExpect(status().isForbidden());
		assertThat(countOfIntegrations()).isEqualTo(1);
	}

	@Test
	void aCoEditorSavesTheBodyWhenTheListIsLeftOut() throws Exception {
		saveAs(105, null).andExpect(status().isOk());
		assertThat(countOfIntegrations()).isEqualTo(1);
	}

	@Test
	void aCoEditorSavesTheBodyWhenTheListIsTheStoredOne() throws Exception {
		saveAs(105, "[\"ARCHITECTURE\"]").andExpect(status().isOk());
		assertThat(countOfIntegrations()).isEqualTo(1);
	}

	@Test
	void theCaptainSavesTheBodyWhenTheListIsTheStoredOne() throws Exception {
		saveAs(101, "[\"ARCHITECTURE\"]").andExpect(status().isOk());
		assertThat(countOfIntegrations()).isEqualTo(1);
	}

	/** Saves the body as the user, at the version the post has now; a null list is left out of the body. */
	private ResultActions saveAs(long userId, String integrations) throws Exception {
		long version = this.jdbcTemplate.queryForObject("select version from tb_post where id = 10", Long.class);
		String list = integrations == null ? "" : ", \"integrations\": " + integrations;
		return this.mockMvc.perform(put(POST).with(TestUsers.signedInWithId(userId + "@example.com", userId)).with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"title\": \"" + TITLE + "\", \"slug\": \"draft-of-editor\", \"content\": \"new body\", \"version\": "
					+ version + list + "}"));
	}

	private long countOfIntegrations() {
		return this.jdbcTemplate.queryForObject("select count(*) from tb_post_integration where post_id = 10", Long.class);
	}

}
