package com.simpleblog;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.simpleblog.service.UserService;
import com.simpleblog.service.UserSettingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * The nine decision tools over MCP, against {@link DecisionFixtures}, with the key of user 1 (the author) and of user 2 (no right). Each
 * test runs in a transaction that is rolled back. The tools run on the same code as the screen's writes, so the rules are checked there;
 * these tests check the answers, the channels and the refusal text.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = DecisionFixtures.SQL)
class McpDecisionToolsTests {

	private static final String ARGS_PLAN = "\"slug\": \"plan\"";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserSettingService settings;

	@Autowired
	private UserService users;

	private McpTestClient owner;

	private McpTestClient outsider;

	@BeforeEach
	void keys() {
		this.owner = new McpTestClient(this.mockMvc, this.settings.renewAccessKey(1L).mcpAccessKey());
		this.outsider = new McpTestClient(this.mockMvc, this.settings.renewAccessKey(2L).mcpAccessKey());
	}

	@Test
	void anAgentRaisesAQuestionAndReadsItBack() throws Exception {
		this.owner.call("create_decision_issue", "{" + ARGS_PLAN + ", \"question\": \"Queue?\", \"agentName\": \"architect\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.issueId").isNumber());
		this.owner.call("list_decision_issues", "{" + ARGS_PLAN + "}")
			.andExpect(jsonPath("$.result.structuredContent.issues.length()").value(2));
	}

	@Test
	void anAgentDecisionWhileALiveOneExistsIsRefused() throws Exception {
		this.owner.call("create_decision", "{\"issueId\": 9001, \"content\": \"Use Redis\", \"rationale\": \"r\","
				+ " \"contextAnchor\": \"## Store\", \"contextVersion\": 0, \"status\": \"PENDING\", \"agentName\": \"architect\"}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("live decision")));
	}

	@Test
	void theNoRightRefusalIsOneTextForTheOutsider() throws Exception {
		this.outsider.call("read_decision_issue", "{\"issueId\": 9001}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value("No architecture document you may edit has this."));
		this.outsider.call("read_decision_issue", "{\"issueId\": 424242}")
			.andExpect(jsonPath("$.result.content[0].text").value("No architecture document you may edit has this."));
	}

	@Test
	void aConsoleApprovalIsRecordedOnTheConsoleChannelForTheKeysUser() throws Exception {
		this.owner.call("record_decision_answer", "{\"issueId\": 9001, \"decisionId\": 9001,"
				+ " \"currentStatus\": \"PENDING\", \"status\": \"DECIDED\", \"agentName\": \"architect\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.status").value("DECIDED"));
		this.owner.call("list_decision_events", "{" + ARGS_PLAN + "}")
			.andExpect(jsonPath("$.result.structuredContent.events[1].channel").value("CONSOLE"))
			.andExpect(jsonPath("$.result.structuredContent.events[1].status").value("DECIDED"));
	}

	@Test
	void applyIsRefusedForAPendingDecision() throws Exception {
		this.owner.call("apply_decision", "{\"decisionId\": 9001, \"agentName\": \"architect\"}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("PENDING")));
	}

	@Test
	void aSyncIsRecordedAfterApplyAndAClearedWhenTheDecisionIsRevoked() throws Exception {
		this.owner.call("record_decision_answer", "{\"issueId\": 9001, \"decisionId\": 9001,"
				+ " \"currentStatus\": \"PENDING\", \"status\": \"DECIDED\", \"agentName\": \"architect\"}");
		this.owner.call("apply_decision", "{\"decisionId\": 9001, \"agentName\": \"architect\"}")
			.andExpect(jsonPath("$.result.isError").value(false));
		this.owner.call("sync_decision_issue", "{\"issueId\": 9001, \"decisionId\": 9001,"
				+ " \"anchor\": \"## Store\", \"version\": 0, \"agentName\": \"architect\"}")
			.andExpect(jsonPath("$.result.isError").value(false));
		this.owner.call("record_decision_answer", "{\"issueId\": 9001, \"decisionId\": 9001,"
				+ " \"currentStatus\": \"APPLIED\", \"status\": \"REVOKED\", \"agentName\": \"architect\"}")
			.andExpect(jsonPath("$.result.isError").value(false));
		this.owner.call("sync_decision_issue", "{\"issueId\": 9001, \"agentName\": \"architect\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.decisionId").value(org.hamcrest.Matchers.nullValue()))
			.andExpect(jsonPath("$.result.structuredContent.status").value(org.hamcrest.Matchers.nullValue()));
	}

	@Test
	void anOpinionIsRecordedAndChangesNoDecision() throws Exception {
		this.owner.call("create_opinion", "{\"issueId\": 9001, \"content\": \"Consider it\", \"agentName\": \"architect\"}")
			.andExpect(jsonPath("$.result.isError").value(false));
		this.owner.call("list_decision_issues", "{" + ARGS_PLAN + ", \"filter\": \"pending\"}")
			.andExpect(jsonPath("$.result.structuredContent.issues.length()").value(1));
	}

	@Test
	void theEventsAfterTheCursorAreListedWithTheLastEventId() throws Exception {
		this.owner.call("list_decision_events", "{" + ARGS_PLAN + ", \"after\": 9001}")
			.andExpect(jsonPath("$.result.structuredContent.events.length()").value(0))
			.andExpect(jsonPath("$.result.structuredContent.lastEventId").value(9001));
	}

	@Test
	void aReplacementAnswersTheNewDecisionAndTheCreateEvent() throws Exception {
		this.owner.call("record_decision_answer", "{" + ARGS_PLAN + ", \"issueId\": 9001, \"decisionId\": 9001,"
				+ " \"currentStatus\": \"PENDING\", \"status\": \"REVOKED\", \"replacement\": {\"content\": \"Use Postgres\"},"
				+ " \"agentName\": \"architect\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.decisionId").value(org.hamcrest.Matchers.not(9001)))
			.andExpect(jsonPath("$.result.structuredContent.status").value("DECIDED"));
	}

	@Test
	void theUnsyncedFilterFollowsWhatIsWrittenBack() throws Exception {
		this.owner.call("record_decision_answer", "{\"issueId\": 9001, \"decisionId\": 9001, \"currentStatus\": \"PENDING\","
				+ " \"status\": \"DECIDED\", \"agentName\": \"architect\"}");
		this.owner.call("apply_decision", "{\"decisionId\": 9001, \"agentName\": \"architect\"}");
		unsyncedCount(1);
		this.owner.call("sync_decision_issue", "{\"issueId\": 9001, \"decisionId\": 9001, \"anchor\": \"## Store\","
				+ " \"version\": 0, \"agentName\": \"architect\"}");
		unsyncedCount(0);
		this.owner.call("record_decision_answer", "{\"issueId\": 9001, \"decisionId\": 9001, \"currentStatus\": \"APPLIED\","
				+ " \"status\": \"REVOKED\", \"agentName\": \"architect\"}");
		unsyncedCount(1);
		this.owner.call("sync_decision_issue", "{\"issueId\": 9001, \"agentName\": \"architect\"}");
		unsyncedCount(0);
	}

	@Test
	void aLongAgentNameAndAStatusWithoutDecisionAreRefused() throws Exception {
		String longName = "a".repeat(51);
		this.owner.call("create_decision_issue", "{" + ARGS_PLAN + ", \"question\": \"q\", \"agentName\": \"" + longName + "\"}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("agentName")));
		this.owner.call("record_decision_answer", "{\"issueId\": 9001, \"currentStatus\": \"PENDING\", \"status\": \"DECIDED\","
				+ " \"replacement\": {\"content\": \"x\"}, \"agentName\": \"architect\"}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("decisionId")));
	}

	@Test
	void anUnknownFilterIsRefused() throws Exception {
		this.owner.call("list_decision_issues", "{" + ARGS_PLAN + ", \"filter\": \"bogus\"}")
			.andExpect(jsonPath("$.result.isError").value(true));
	}

	private void unsyncedCount(int expected) throws Exception {
		this.owner.call("list_decision_issues", "{" + ARGS_PLAN + ", \"filter\": \"unsynced\"}")
			.andExpect(jsonPath("$.result.structuredContent.issues.length()").value(expected));
	}

}
