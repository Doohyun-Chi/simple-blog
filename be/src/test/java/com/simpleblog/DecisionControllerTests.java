package com.simpleblog;

import static com.simpleblog.McpTestClient.MCP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.simpleblog.service.UserSettingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * The decision operations of the public API and the Monitor endpoint, against {@link DecisionFixtures}. Each test runs in a transaction
 * that is rolled back. The write rules are checked here on the screen's channel; the tools are tested in McpDecisionToolsTests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = DecisionFixtures.SQL)
class DecisionControllerTests {

	private static final String PLAN = "/public/api/v1/post/plan";

	private static final String ISSUES = PLAN + "/decision-issues";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserSettingService settings;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void authorRaisesAQuestionAndTheListShowsIt() throws Exception {
		this.mockMvc.perform(post(ISSUES).with(TestUsers.signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"question\": \"Cache or not?\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.question").value("Cache or not?"))
			.andExpect(jsonPath("$.author").value("Owner"));
		this.mockMvc.perform(get(ISSUES).with(TestUsers.signedIn()))
			.andExpect(jsonPath("$.issues[*].question").value(org.hamcrest.Matchers.hasItem("Cache or not?")));
	}

	@Test
	void aPersonDecisionWhileAnotherIsLiveIsConflictAndTheBodyIsTheIssue() throws Exception {
		this.mockMvc.perform(post(ISSUES + "/9001/decisions").with(TestUsers.signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"content\": \"Use Redis\", \"status\": \"DECIDED\"}"))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.id").value(9001))
			.andExpect(jsonPath("$.decisions.length()").value(2));
	}

	@Test
	void anOpinionIsAcceptedWhileADecisionIsLive() throws Exception {
		this.mockMvc.perform(post(ISSUES + "/9001/decisions").with(TestUsers.signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"content\": \"Think more\", \"status\": \"OPINION\"}"))
			.andExpect(status().isCreated());
	}

	@Test
	void aPersonApprovesAPendingDecisionAndTheEventIsApprove() throws Exception {
		this.mockMvc.perform(put(ISSUES + "/9001/decisions/9001/status").with(TestUsers.signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"currentStatus\": \"PENDING\", \"status\": \"DECIDED\"}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.decisions[0].status").value("DECIDED"))
			.andExpect(jsonPath("$.events[1].action").value("APPROVE"))
			.andExpect(jsonPath("$.events[1].channel").value("WEB"));
	}

	@Test
	void aStaleCurrentStatusIsConflictAndNothingChanges() throws Exception {
		this.mockMvc.perform(put(ISSUES + "/9001/decisions/9001/status").with(TestUsers.signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"currentStatus\": \"DECIDED\", \"status\": \"REVOKED\"}"))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.decisions[0].status").value("PENDING"));
		assertThat(countOfEvents()).isEqualTo(1);
	}

	@Test
	void approvingFromAnotherStatusThanPendingIsBadRequest() throws Exception {
		this.mockMvc.perform(put(ISSUES + "/9001/decisions/9001/status").with(TestUsers.signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"currentStatus\": \"APPLIED\", \"status\": \"DECIDED\"}"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void anOpinionHasNoStatusToChange() throws Exception {
		this.mockMvc.perform(put(ISSUES + "/9001/decisions/9002/status").with(TestUsers.signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"currentStatus\": \"PENDING\", \"status\": \"REVOKED\"}"))
			.andExpect(status().isConflict());
	}

	@Test
	void aRevocationWithReplacementAddsTheNewDecisionInTheSameChange() throws Exception {
		this.mockMvc.perform(put(ISSUES + "/9001/decisions/9001/status").with(TestUsers.signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("""
						{"currentStatus": "PENDING", "status": "REVOKED",
						 "replacement": {"content": "Use Postgres", "rationale": "Team knows it", "contextAnchor": "## Store"}}"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.decisions.length()").value(3))
			.andExpect(jsonPath("$.events[1].action").value("REVOKE"))
			.andExpect(jsonPath("$.events[2].action").value("CREATE"));
	}

	@Test
	void aReplacementWithDecidedIsBadRequest() throws Exception {
		this.mockMvc.perform(put(ISSUES + "/9001/decisions/9001/status").with(TestUsers.signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("""
						{"currentStatus": "PENDING", "status": "DECIDED", "replacement": {"content": "x"}}"""))
			.andExpect(status().isBadRequest());
	}

	@Test
	void someoneWithNoRightGetsTheSameNotFoundAsForAPostWithoutTheIntegration() throws Exception {
		this.mockMvc.perform(get(ISSUES).with(TestUsers.signedInWithId("other@example.com", 2)))
			.andExpect(status().isNotFound());
		this.mockMvc.perform(post(ISSUES).with(TestUsers.signedInWithId("other@example.com", 2)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"question\": \"x\"}"))
			.andExpect(status().isNotFound());
		this.mockMvc.perform(get("/public/api/v1/post/bare/decision-issues").with(TestUsers.signedIn()))
			.andExpect(status().isNotFound());
	}

	@Test
	void aReadWithoutSignInIsUnauthorized() throws Exception {
		this.mockMvc.perform(get(ISSUES)).andExpect(status().isUnauthorized());
	}

	@Test
	void theAuthorSeesTheCountOfPendingDecisionsAndOthersDoNot() throws Exception {
		// One decision of each other status joins the fixture's PENDING and OPINION: only the DECIDED one is unapplied.
		String insert = "insert into tb_decision (ID, ISSUE_ID, CONTENT, RATIONALE, CONTEXT_ANCHOR, CONTEXT_VERSION, STATUS, AUTHOR_KIND,"
				+ " AUTHOR_ID, AGENT_NAME, CREATED_DATETIME) values (?, 9001, 'x', NULL, NULL, 0, ?, 'AGENT', 1, 'architect',"
				+ " '2020-01-05 00:00:00')";
		this.jdbcTemplate.update(insert, 9003L, "DECIDED");
		this.jdbcTemplate.update(insert, 9004L, "APPLIED");
		this.jdbcTemplate.update(insert, 9005L, "REVOKED");
		this.mockMvc.perform(get(PLAN + "/integration-activity").with(TestUsers.signedIn()))
			.andExpect(jsonPath("$.pendingDecisions").value(1))
			.andExpect(jsonPath("$.unappliedDecisions").value(1));
		this.mockMvc.perform(get(PLAN + "/integration-activity").with(TestUsers.signedInWithId("other@example.com", 2)))
			.andExpect(status().isNotFound());
	}

	@Test
	void aCursorAboveTheLastEventGivesNoIssueAndABadCursorIsBadRequest() throws Exception {
		this.mockMvc.perform(get(ISSUES + "?after=9001").with(TestUsers.signedIn()))
			.andExpect(jsonPath("$.issues.length()").value(0))
			.andExpect(jsonPath("$.lastEventId").value(9001));
		this.mockMvc.perform(get(ISSUES + "?after=abc").with(TestUsers.signedIn())).andExpect(status().isBadRequest());
		this.mockMvc.perform(get(ISSUES + "?after=-1").with(TestUsers.signedIn())).andExpect(status().isBadRequest());
	}

	@Test
	void aPendingIssueComesFirstInTheList() throws Exception {
		this.mockMvc.perform(post(ISSUES).with(TestUsers.signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"question\": \"Later\"}"));
		this.mockMvc.perform(get(ISSUES).with(TestUsers.signedIn()))
			.andExpect(jsonPath("$.issues[0].id").value(9001));
	}

	@Test
	void theMonitorAnswersTheKeyAndRefusesAMissingOrWrongOne() throws Exception {
		String key = this.settings.renewAccessKey(1L).mcpAccessKey();
		this.mockMvc.perform(get(MCP + "/post/plan/decision-events?after=0")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + key))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.events[0].action").value("CREATE"))
			.andExpect(jsonPath("$.lastEventId").value(9001));
		this.mockMvc.perform(get(MCP + "/post/plan/decision-events")).andExpect(status().isUnauthorized());
		this.mockMvc.perform(get(MCP + "/post/plan/decision-events")
				.header(HttpHeaders.AUTHORIZATION, "Bearer wrong")).andExpect(status().isUnauthorized());
	}

	private long countOfEvents() {
		return this.jdbcTemplate.queryForObject("select count(*) from tb_decision_event where issue_id = 9001", Long.class);
	}

}
