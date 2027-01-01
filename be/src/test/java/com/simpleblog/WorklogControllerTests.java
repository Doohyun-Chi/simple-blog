package com.simpleblog;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** The worklog operations of the public API (be/apispec.yaml), against the fixtures. Each test is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = DecisionFixtures.SQL)
@Sql(statements = WorklogFixtures.SQL)
class WorklogControllerTests {

	private static final String WORKLOGS = "/public/api/v1/post/plan/worklogs";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void theListIsNewestFirstAndAnOpenWorklogShowsItsTotals() throws Exception {
		insertWorklog(9101L, "OPEN", "2026-06-01 09:00:00");
		insertWorklog(9102L, "OPEN", "2026-06-02 09:00:00");
		this.mockMvc.perform(get(WORKLOGS).with(TestUsers.signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.worklogs[0].id").value(9102))
			.andExpect(jsonPath("$.worklogs[1].id").value(9101))
			.andExpect(jsonPath("$.worklogs[1].totals.totalSeconds").value(0));
	}

	@Test
	void theSessionIdOfAnAgentIsInNoAnswer() throws Exception {
		insertWorklog(9101L, "OPEN", "2026-06-01 09:00:00");
		insertEntry(9201L, 9101L, "AGENT", "09:00:00", "09:10:00", "secret-session");
		this.mockMvc.perform(get(WORKLOGS + "/9101").with(TestUsers.signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.entries[0].durationSeconds").value(600))
			.andExpect(jsonPath("$.entries[0].sessionId").doesNotExist())
			.andExpect(jsonPath("$.gaps").isEmpty());
		this.mockMvc.perform(get(WORKLOGS).with(TestUsers.signedIn()))
			.andExpect(jsonPath("$.worklogs[0].entryCount").value(1));
	}

	@Test
	void completingStoresTheTotalsAndMakesADecisionGap() throws Exception {
		insertWorklog(9101L, "OPEN", "2026-06-01 09:00:00");
		insertEntry(9201L, 9101L, "AGENT", "09:00:00", "09:10:00", "s1");
		insertEntry(9202L, 9101L, "HUMAN", "10:30:00", "10:40:00", null);
		this.mockMvc.perform(put(WORKLOGS + "/9101/status").with(TestUsers.signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"COMPLETED\"}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("COMPLETED"))
			.andExpect(jsonPath("$.completedChannel").value("WEB"))
			.andExpect(jsonPath("$.totals.totalSeconds").value(6000))
			.andExpect(jsonPath("$.totals.workedSeconds").value(1200))
			.andExpect(jsonPath("$.totals.stalledSeconds").value(4800))
			.andExpect(jsonPath("$.entries[?(@.kind == 'STALLED')].stallReason").value(hasItem("DECISION")))
			.andExpect(jsonPath("$.entries[?(@.kind == 'STALLED')].refs[0].issueId").value(hasItem(9001)))
			.andExpect(jsonPath("$.entries[?(@.kind == 'STALLED')].refs[0].question").value(hasItem("Which store?")))
			.andExpect(jsonPath("$.gaps").isEmpty());
	}

	@Test
	void completingTwiceAnswersTheWorklogWithConflict() throws Exception {
		insertWorklog(9101L, "OPEN", "2026-06-01 09:00:00");
		insertEntry(9201L, 9101L, "AGENT", "09:00:00", "09:10:00", "s1");
		complete(9101L).andExpect(status().isOk());
		complete(9101L)
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.status").value("COMPLETED"))
			.andExpect(jsonPath("$.id").value(9101));
	}

	@Test
	void aStatusOtherThanCompletedIsBadRequest() throws Exception {
		insertWorklog(9101L, "OPEN", "2026-06-01 09:00:00");
		this.mockMvc.perform(put(WORKLOGS + "/9101/status").with(TestUsers.signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"OPEN\"}"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void aWorklogThatIsNotThereOrNotOfThePostIsNotFound() throws Exception {
		insertWorklog(9101L, "OPEN", "2026-06-01 09:00:00");
		this.mockMvc.perform(get(WORKLOGS + "/424242").with(TestUsers.signedIn())).andExpect(status().isNotFound());
	}

	@Test
	void aUserWithoutTheRightIsNotFound() throws Exception {
		insertWorklog(9101L, "OPEN", "2026-06-01 09:00:00");
		this.mockMvc.perform(get(WORKLOGS + "/9101").with(TestUsers.signedIn("other@example.com")))
			.andExpect(status().isNotFound());
	}

	private org.springframework.test.web.servlet.ResultActions complete(long worklogId) throws Exception {
		return this.mockMvc.perform(put(WORKLOGS + "/" + worklogId + "/status").with(TestUsers.signedIn()).with(csrf())
			.contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"COMPLETED\"}"));
	}

	private void insertWorklog(long id, String status, String created) {
		this.jdbcTemplate.update("insert into tb_worklog (ID, POST_ID, POST_TITLE, TITLE, STATUS, CREATED_DATETIME) values (?, 1101,"
				+ " 'Plan', 'Design', ?, ?)", id, status, created);
	}

	private void insertEntry(long id, long worklogId, String kind, String start, String end, String session) {
		this.jdbcTemplate.update("insert into tb_worklog_entry (ID, WORKLOG_ID, KIND, STAGE, SUMMARY, ACTOR_ID, AGENT_NAME, SESSION_ID,"
				+ " STARTED_DATETIME, ENDED_DATETIME, ACTIVE_SECONDS, CREATED_DATETIME) values (?, ?, ?, 'BE', 'work', 1, 'architect', ?,"
				+ " ?, ?, ?, ?)", id, worklogId, kind, session, "2026-06-01 " + start, "2026-06-01 " + end,
				"AGENT".equals(kind) ? 300 : null, "2026-06-01 " + end);
	}

}
