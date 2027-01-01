package com.simpleblog;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/**
 * Who may decide on a post linked to a circle: the author, the Captain and a co-editor with EDIT may; a member without EDIT, an outsider,
 * a deleted post and a post whose ARCHITECTURE integration was removed all get the same 404. Post 10 is the draft of user 102, linked to
 * circle 2 (Captain 101, EDITOR 102); 105 is a co-editor with EDIT, 103 a READER without it. Each test runs in a rolled back transaction.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class DecisionCircleTests {

	private static final String ISSUES = "/public/api/v1/post/draft-of-editor/decision-issues";

	private static final String QUESTION = "{\"question\": \"Cache?\"}";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void linkAndIntegrate() {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 2,"
				+ " '2026-12-02 00:00:00', true)");
		this.jdbcTemplate.update("update tb_post set status = 'private' where id = 10");
		this.jdbcTemplate.update("insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE)"
				+ " values (91, 2, 105, 'CREW', 'READER', 'EDIT', '2026-12-02 00:00:00')");
		this.jdbcTemplate.update("insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE)"
				+ " values (92, 2, 103, 'CREW', 'READER', '', '2026-12-02 00:00:00')");
		this.jdbcTemplate.update("insert into tb_post_integration (POST_ID, INTEGRATION_TYPE, CREATED_DATETIME)"
				+ " values (10, 'ARCHITECTURE', '2026-12-02 00:00:00')");
	}

	@Test
	void theCaptainMayRaiseAQuestion() throws Exception {
		raiseAs(TestUsers.signedInWithId("captain@example.com", 101)).andExpect(status().isCreated());
	}

	@Test
	void aCoEditorWithEditMayRaiseAQuestion() throws Exception {
		raiseAs(TestUsers.signedInWithId("newbie@example.com", 105)).andExpect(status().isCreated());
	}

	@Test
	void theAuthorMayRaiseAQuestion() throws Exception {
		raiseAs(TestUsers.signedInWithId("editor@example.com", 102)).andExpect(status().isCreated());
	}

	@Test
	void aMemberWithoutEditIsNotFound() throws Exception {
		raiseAs(TestUsers.signedInWithId("reader@example.com", 103)).andExpect(status().isNotFound());
		this.mockMvc.perform(get(ISSUES).with(TestUsers.signedInWithId("reader@example.com", 103))).andExpect(status().isNotFound());
	}

	@Test
	void anOutsiderIsNotFound() throws Exception {
		raiseAs(TestUsers.signedInWithId("outsider@example.com", 104)).andExpect(status().isNotFound());
	}

	@Test
	void aDeletedPostIsNotFoundAndItsRowsStayUnseen() throws Exception {
		this.jdbcTemplate.update("delete from tb_post where id = 10");
		this.mockMvc.perform(get(ISSUES).with(TestUsers.signedInWithId("captain@example.com", 101)))
			.andExpect(status().isNotFound());
		raiseAs(TestUsers.signedInWithId("captain@example.com", 101)).andExpect(status().isNotFound());
	}

	@Test
	void aRemovedIntegrationIsNotFoundForTheWriteAndTheRead() throws Exception {
		this.jdbcTemplate.update("delete from tb_post_integration where post_id = 10");
		this.mockMvc.perform(get(ISSUES).with(TestUsers.signedInWithId("captain@example.com", 101)))
			.andExpect(status().isNotFound());
		raiseAs(TestUsers.signedInWithId("captain@example.com", 101)).andExpect(status().isNotFound());
	}

	private ResultActions raiseAs(RequestPostProcessor user) throws Exception {
		return this.mockMvc.perform(post(ISSUES).with(user).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(QUESTION));
	}

}
