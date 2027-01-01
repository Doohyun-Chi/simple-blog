package com.simpleblog;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.hamcrest.Matchers.containsString;

import com.simpleblog.service.UserSettingService;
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
 * Who may read and write a worklog: a co-editor may, a member of the circle without EDIT may not, and a removed integration or a deleted
 * post answers the same not-found, on the web and over MCP. Against the fixtures; each test is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = DecisionFixtures.SQL)
@Sql(statements = CircleFixtures.SQL)
@Sql(statements = WorklogFixtures.SQL)
class WorklogRightsTests {

	private static final String WORKLOGS = "/public/api/v1/post/plan/worklogs";

	private static final String NO_DOCUMENT = "No architecture document you may edit has this.";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private UserSettingService settings;

	@BeforeEach
	void worklogOfThePlanPost() {
		this.jdbcTemplate.update("insert into tb_worklog (ID, POST_ID, POST_TITLE, TITLE, STATUS, CREATED_DATETIME) values"
				+ " (9101, 1101, 'Plan', 'Design', 'OPEN', '2026-06-01 09:00:00')");
	}

	@Test
	void aCoEditorOfTheCircleListingThePostMayReadTheWorklog() throws Exception {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (1101, 1,"
				+ " '2026-06-01 00:00:00', true)");
		this.mockMvc.perform(get(WORKLOGS).with(TestUsers.signedInWithId("editor@example.com", 102)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.worklogs[0].id").value(9101));
		this.mockMvc.perform(get(WORKLOGS + "/9101").with(TestUsers.signedInWithId("editor@example.com", 102)))
			.andExpect(status().isOk());
	}

	@Test
	void aMemberWithoutEditRightIsNotFound() throws Exception {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (1101, 1,"
				+ " '2026-06-01 00:00:00', true)");
		this.mockMvc.perform(get(WORKLOGS + "/9101").with(TestUsers.signedInWithId("reader@example.com", 103)))
			.andExpect(status().isNotFound());
		this.mockMvc.perform(put9101(TestUsers.signedInWithId("reader@example.com", 103)))
			.andExpect(status().isNotFound());
	}

	@Test
	void aCoEditorMayRecordWorkOverMcpAndAMemberWithoutEditMayNot() throws Exception {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (1101, 1,"
				+ " '2026-06-01 00:00:00', true)");
		String args = "{\"worklogId\": 9101, \"kind\": \"AGENT\", \"stage\": \"BE\", \"summary\": \"did it\","
				+ " \"startedDate\": \"2026-06-01T09:00:00+09:00\", \"endedDate\": \"2026-06-01T09:10:00+09:00\","
				+ " \"agentName\": \"architect\", \"sessionId\": \"s1\", \"activeSeconds\": 300, \"usage\": [{\"model\": \"m\","
				+ " \"callCount\": 1, \"outputTokens\": 1, \"cacheReadTokens\": 0, \"cacheWriteTokens\": 0,"
				+ " \"uncachedInputTokens\": 1}]}";
		new McpTestClient(this.mockMvc, this.settings.renewAccessKey(102L).mcpAccessKey()).call("record_work", args)
			.andExpect(jsonPath("$.result.isError").value(false));
		new McpTestClient(this.mockMvc, this.settings.renewAccessKey(103L).mcpAccessKey()).call("record_work", args)
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(NO_DOCUMENT));
	}

	@Test
	void aRemovedIntegrationIsNotFoundOnTheWebAndOverMcp() throws Exception {
		this.jdbcTemplate.update("delete from tb_post_integration where post_id = 1101");
		this.mockMvc.perform(get(WORKLOGS + "/9101").with(TestUsers.signedIn())).andExpect(status().isNotFound());
		mcpRead().andExpect(jsonPath("$.result.content[0].text").value(NO_DOCUMENT));
	}

	@Test
	void aDeletedPostIsNotFoundOnTheWebAndOverMcp() throws Exception {
		this.jdbcTemplate.update("delete from tb_post_integration where post_id = 1101");
		this.jdbcTemplate.update("delete from tb_post where id = 1101");
		this.mockMvc.perform(get(WORKLOGS + "/9101").with(TestUsers.signedIn())).andExpect(status().isNotFound());
		mcpRead().andExpect(jsonPath("$.result.content[0].text").value(NO_DOCUMENT));
	}

	@Test
	void theSessionIdIsInNoMcpAnswer() throws Exception {
		this.jdbcTemplate.update("insert into tb_worklog_entry (ID, WORKLOG_ID, KIND, STAGE, SUMMARY, ACTOR_ID, AGENT_NAME, SESSION_ID,"
				+ " STARTED_DATETIME, ENDED_DATETIME, ACTIVE_SECONDS, CREATED_DATETIME) values (9201, 9101, 'AGENT', 'BE', 'work', 1,"
				+ " 'architect', 'secret-session', '2026-06-01 09:00:00', '2026-06-01 09:10:00', 300, '2026-06-01 09:10:00')");
		mcpRead().andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.not(containsString("secret-session"))));
		this.mockMvc.perform(get(WORKLOGS + "/9101").with(TestUsers.signedIn()))
			.andExpect(content().string(org.hamcrest.Matchers.not(containsString("secret-session"))));
	}

	private org.springframework.test.web.servlet.RequestBuilder put9101(org.springframework.test.web.servlet.request.RequestPostProcessor as) {
		return org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(WORKLOGS + "/9101/status").with(as).with(csrf())
			.contentType(org.springframework.http.MediaType.APPLICATION_JSON).content("{\"status\": \"COMPLETED\"}");
	}

	private org.springframework.test.web.servlet.ResultActions mcpRead() throws Exception {
		return new McpTestClient(this.mockMvc, this.settings.renewAccessKey(1L).mcpAccessKey())
			.call("read_worklog", "{\"worklogId\": 9101}");
	}

}
