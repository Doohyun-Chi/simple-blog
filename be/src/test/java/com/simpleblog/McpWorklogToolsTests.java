package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.hamcrest.Matchers.containsString;

import java.util.regex.Matcher;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.simpleblog.service.UserService;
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
 * The four worklog tools over MCP, against the fixtures, with the key of the author (user 1) and of user 2 (no right). Each test runs in a
 * transaction that is rolled back. The answers, the channel and the refusal texts are checked here.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = DecisionFixtures.SQL)
@Sql(statements = WorklogFixtures.SQL)
class McpWorklogToolsTests {

	private static final String PLAN = "\"slug\": \"plan\"";

	private static final String WORKLOG = "\"worklogId\": %d";

	private static final java.util.regex.Pattern WORKLOG_ID = java.util.regex.Pattern.compile("worklogId\\\\?\":(\\d+)");

	private static final String NO_DOCUMENT = "No architecture document you may edit has this.";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserSettingService settings;

	@Autowired
	private UserService users;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private ObjectMapper mapper;

	private McpTestClient owner;

	private McpTestClient outsider;

	@BeforeEach
	void keys() {
		this.owner = new McpTestClient(this.mockMvc, this.settings.renewAccessKey(1L).mcpAccessKey());
		this.outsider = new McpTestClient(this.mockMvc, this.settings.renewAccessKey(2L).mcpAccessKey());
	}

	@Test
	void openingTwiceKeepsOneWorklogAndKeepsItsTitle() throws Exception {
		long first = openedId("Design");
		this.owner.call("open_worklog", "{" + PLAN + ", \"title\": \"Other\"}")
			.andExpect(jsonPath("$.result.structuredContent.created").value(false))
			.andExpect(jsonPath("$.result.structuredContent.title").value("Design"))
			.andExpect(jsonPath("$.result.structuredContent.worklogId").value(first));
	}

	@Test
	void aRetryOfTheSameAgentIntervalIsRefusedAndTouchingIntervalsOfTheSessionAreAccepted() throws Exception {
		long worklog = openedId("Design");
		record(worklog, "AGENT", "s1", "2026-06-01T09:00:00+09:00", "2026-06-01T09:10:00+09:00")
			.andExpect(jsonPath("$.result.isError").value(false));
		record(worklog, "AGENT", "s1", "2026-06-01T09:00:00+09:00", "2026-06-01T09:10:00+09:00")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(containsString("overlaps")));
		record(worklog, "AGENT", "s1", "2026-06-01T09:10:00+09:00", "2026-06-01T09:20:00+09:00")
			.andExpect(jsonPath("$.result.isError").value(false));
	}

	@Test
	void aHumanEntryTakesNoSessionAndAPrOrCommitMustBeWellFormed() throws Exception {
		long worklog = openedId("Design");
		record(worklog, "HUMAN", "s1", "2026-06-01T09:00:00+09:00", "2026-06-01T09:10:00+09:00")
			.andExpect(jsonPath("$.result.isError").value(true));
		recordWithRefs(worklog, "[{\"kind\": \"PR\", \"value\": \"javascript:alert(1)\"}]")
			.andExpect(jsonPath("$.result.isError").value(true));
		recordWithRefs(worklog, "[{\"kind\": \"COMMIT\", \"value\": \"not-hex\"}]")
			.andExpect(jsonPath("$.result.isError").value(true));
		recordWithRefs(worklog, "[{\"kind\": \"DECISION\", \"decisionId\": 424242}]")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(containsString("decision of the post")));
	}

	@Test
	void completingRecordsTheConsoleChannelAndNothingIsRecordedAfterwards() throws Exception {
		long worklog = openedId("Design");
		record(worklog, "AGENT", "s1", "2026-06-01T09:00:00+09:00", "2026-06-01T09:10:00+09:00");
		complete(worklog, "[]").andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.status").value("COMPLETED"));
		assertThat(this.jdbcTemplate.queryForObject("select completed_channel from tb_worklog where id = ?", String.class, worklog))
			.isEqualTo("CONSOLE");
		complete(worklog, "[]").andExpect(jsonPath("$.result.content[0].text").value("The worklog is completed already."));
		record(worklog, "AGENT", "s2", "2026-06-01T11:00:00+09:00", "2026-06-01T11:10:00+09:00")
			.andExpect(jsonPath("$.result.isError").value(true));
	}

	@Test
	void aGapReasonMatchingAGapIsAcceptedAndOneMatchingNoGapIsRefused() throws Exception {
		long worklog = openedId("Design");
		record(worklog, "AGENT", "s1", "2026-06-01T09:00:00+09:00", "2026-06-01T09:10:00+09:00");
		record(worklog, "AGENT", "s1", "2026-06-01T09:20:00+09:00", "2026-06-01T09:30:00+09:00");
		complete(worklog, "[{\"startedDate\": \"2026-06-01T09:00:00+09:00\", \"endedDate\": \"2026-06-01T09:05:00+09:00\","
				+ " \"reason\": \"CHECK\"}]")
			.andExpect(jsonPath("$.result.isError").value(true));
		complete(worklog, "[{\"startedDate\": \"2026-06-01T09:10:00+09:00\", \"endedDate\": \"2026-06-01T09:20:00+09:00\","
				+ " \"reason\": \"CHECK\"}]")
			.andExpect(jsonPath("$.result.isError").value(false));
	}

	@Test
	void aWorklogReferenceCarriesTheNumberOfItsIssue() throws Exception {
		long worklog = openedId("Design");
		recordWithRefs(worklog, "[{\"kind\": \"DECISION\", \"decisionId\": 9001}]")
			.andExpect(jsonPath("$.result.isError").value(false));
		this.owner.call("read_worklog", "{" + String.format(WORKLOG, worklog) + "}")
			.andExpect(jsonPath("$.result.content[0].text").value(containsString("\"issueNumber\":1")));
	}

	@Test
	void theGapAfterAPendingDecisionIsAboutTheDecision() throws Exception {
		long worklog = openedId("Design");
		record(worklog, "AGENT", "s1", "2026-06-01T09:00:00+09:00", "2026-06-01T09:10:00+09:00");
		record(worklog, "HUMAN", null, "2026-06-01T10:30:00+09:00", "2026-06-01T10:40:00+09:00");
		complete(worklog, "[]").andExpect(jsonPath("$.result.isError").value(false));
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_worklog_ref where kind = 'DECISION' and decision_id = 9003",
				Long.class)).isEqualTo(1L);
	}

	@Test
	void theReadShowsTheAgentsAndTheUsageOfItsEntries() throws Exception {
		long worklog = openedId("Design");
		record(worklog, "AGENT", "s1", "2026-06-01T09:00:00+09:00", "2026-06-01T09:10:00+09:00");
		this.owner.call("read_worklog", "{" + String.format(WORKLOG, worklog) + "}")
			.andExpect(jsonPath("$.result.structuredContent.agents[0].agentName").value("architect"))
			.andExpect(jsonPath("$.result.structuredContent.agents[0].durationSeconds").value(600))
			.andExpect(jsonPath("$.result.structuredContent.agents[0].activeSeconds").value(300))
			.andExpect(jsonPath("$.result.structuredContent.agents[0].usage[0].callCount").value(1))
			.andExpect(jsonPath("$.result.structuredContent.entries[0].sessionId").doesNotExist());
	}

	@Test
	void twoReasonsForOneGapAreRefused() throws Exception {
		long worklog = openedId("Design");
		record(worklog, "AGENT", "s1", "2026-06-01T09:00:00+09:00", "2026-06-01T09:10:00+09:00");
		record(worklog, "AGENT", "s1", "2026-06-01T09:20:00+09:00", "2026-06-01T09:30:00+09:00");
		String gap = "{\"startedDate\": \"2026-06-01T09:10:00+09:00\", \"endedDate\": \"2026-06-01T09:20:00+09:00\", \"reason\": ";
		complete(worklog, "[" + gap + "\"CHECK\"}, " + gap + "\"REVIEW\"}]")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(containsString("two reasons")));
	}

	@Test
	void aGapFromReadWorklogGoesBackUnchangedIntoGapReasons() throws Exception {
		long worklog = openedId("Design");
		record(worklog, "AGENT", "s1", "2026-06-01T09:00:00+09:00", "2026-06-01T09:10:00+09:00");
		record(worklog, "AGENT", "s1", "2026-06-01T09:20:00+09:00", "2026-06-01T09:30:00+09:00");
		String body = this.owner.call("read_worklog", "{" + String.format(WORKLOG, worklog) + "}")
			.andReturn().getResponse().getContentAsString();
		JsonNode gap = this.mapper.readTree(body).path("result").path("structuredContent").path("gaps").get(0);
		String reason = "{\"startedDate\": \"" + gap.get("startedDate").asString() + "\", \"endedDate\": \""
				+ gap.get("endedDate").asString() + "\", \"reason\": \"CHECK\"}";
		complete(worklog, "[" + reason + "]").andExpect(jsonPath("$.result.isError").value(false));
	}

	@Test
	void aBlankOrTooLongSessionIdAndAnOverlongValueAreRefused() throws Exception {
		long worklog = openedId("Design");
		record(worklog, "AGENT", "   ", "2026-06-01T09:00:00+09:00", "2026-06-01T09:10:00+09:00")
			.andExpect(jsonPath("$.result.isError").value(true));
		record(worklog, "AGENT", "s".repeat(101), "2026-06-01T09:00:00+09:00", "2026-06-01T09:10:00+09:00")
			.andExpect(jsonPath("$.result.isError").value(true));
		recordWithRefs(worklog, "[{\"kind\": \"PR\", \"value\": \"https://x.example/" + "a".repeat(490) + "\"}]")
			.andExpect(jsonPath("$.result.isError").value(true));
	}

	@Test
	void modelsThatDifferOnlyInSpacesAreTheSameModel() throws Exception {
		long worklog = openedId("Design");
		String row = "{\"model\": \"%s\", \"callCount\": 1, \"outputTokens\": 1, \"cacheReadTokens\": 0,"
				+ " \"cacheWriteTokens\": 0, \"uncachedInputTokens\": 1}";
		this.owner.call("record_work", "{" + String.format(WORKLOG, worklog) + ", \"kind\": \"AGENT\", \"stage\": \"BE\","
				+ " \"summary\": \"did it\", \"startedDate\": \"2026-06-01T09:00:00+09:00\","
				+ " \"endedDate\": \"2026-06-01T09:10:00+09:00\", \"agentName\": \"architect\", \"sessionId\": \"s1\","
				+ " \"activeSeconds\": 300, \"usage\": [" + String.format(row, "a") + ", " + String.format(row, "a ") + "]}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(containsString("given twice")));
	}

	@Test
	void theRightOfTheDecisionsApplies() throws Exception {
		long worklog = openedId("Design");
		this.outsider.call("read_worklog", "{" + String.format(WORKLOG, worklog) + "}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(NO_DOCUMENT));
		this.owner.call("read_worklog", "{" + String.format(WORKLOG, 424242) + "}")
			.andExpect(jsonPath("$.result.content[0].text").value(NO_DOCUMENT));
	}

	/** The id of the OPEN worklog of the post, opened with {@code title} or already open. */
	private long openedId(String title) throws Exception {
		String body = this.owner.call("open_worklog", "{" + PLAN + ", \"title\": \"" + title + "\"}")
			.andReturn().getResponse().getContentAsString();
		Matcher found = WORKLOG_ID.matcher(body);
		assertThat(found.find()).isTrue();
		return Long.parseLong(found.group(1));
	}

	private org.springframework.test.web.servlet.ResultActions record(long worklog, String kind, String session, String start,
			String end) throws Exception {
		String sessionPart = session == null ? "" : ", \"sessionId\": \"" + session + "\"";
		String usage = "AGENT".equals(kind) ? ", \"activeSeconds\": 300, \"usage\": [{\"model\": \"m\", \"callCount\": 1,"
				+ " \"outputTokens\": 1, \"cacheReadTokens\": 0, \"cacheWriteTokens\": 0, \"uncachedInputTokens\": 1}]" : "";
		return this.owner.call("record_work", "{" + String.format(WORKLOG, worklog) + ", \"kind\": \"" + kind + "\","
				+ " \"stage\": \"BE\", \"summary\": \"did it\", \"startedDate\": \"" + start + "\", \"endedDate\": \"" + end + "\","
				+ " \"agentName\": \"architect\"" + sessionPart + usage + "}");
	}

	private org.springframework.test.web.servlet.ResultActions recordWithRefs(long worklog, String refs) throws Exception {
		return this.owner.call("record_work", "{" + String.format(WORKLOG, worklog) + ", \"kind\": \"HUMAN\", \"stage\": \"BE\","
				+ " \"summary\": \"did it\", \"startedDate\": \"2026-06-01T09:00:00+09:00\","
				+ " \"endedDate\": \"2026-06-01T09:10:00+09:00\", \"agentName\": \"architect\", \"refs\": " + refs + "}");
	}

	private org.springframework.test.web.servlet.ResultActions complete(long worklog, String reasons) throws Exception {
		return this.owner.call("complete_worklog", "{" + String.format(WORKLOG, worklog) + ", \"gapReasons\": " + reasons + "}");
	}

}
