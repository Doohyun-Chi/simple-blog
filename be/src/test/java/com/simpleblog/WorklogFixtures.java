package com.simpleblog;

/**
 * The worklog tests' additions to {@link DecisionFixtures}. Decision 9001 was PENDING from its CREATE event until an APPROVE event in
 * 2020, so it waits for nothing later. Decision 9003 of the same issue was PENDING from 2026-06-01 10:05 and never changed, so a gap
 * after that time is a DECISION gap. Run after DecisionFixtures.SQL. Each test is rolled back.
 */
final class WorklogFixtures {

	static final String SQL = """
			update tb_decision_event set status = 'PENDING' where id = 9001;
			insert into tb_decision_event (ID, ISSUE_ID, DECISION_ID, ACTION, STATUS, CHANNEL, ACTOR_KIND, ACTOR_ID, AGENT_NAME, CREATED_DATETIME)
			values (9010, 9001, 9001, 'APPROVE', 'DECIDED', 'CONSOLE', 'USER', 1, 'architect', '2020-01-04 01:00:00');
			insert into tb_decision (ID, ISSUE_ID, CONTENT, RATIONALE, CONTEXT_ANCHOR, CONTEXT_VERSION, STATUS, AUTHOR_KIND, AUTHOR_ID,
			AGENT_NAME, CREATED_DATETIME) values
			(9003, 9001, 'Use Redis', 'Fast', '## Cache', 0, 'PENDING', 'AGENT', 1, 'architect', '2026-06-01 10:05:00');
			insert into tb_decision_event (ID, ISSUE_ID, DECISION_ID, ACTION, STATUS, CHANNEL, ACTOR_KIND, ACTOR_ID, AGENT_NAME, CREATED_DATETIME)
			values (9003, 9001, 9003, 'CREATE', 'PENDING', 'MCP', 'AGENT', 1, 'architect', '2026-06-01 10:05:00');
			""";

	private WorklogFixtures() {
	}

}
