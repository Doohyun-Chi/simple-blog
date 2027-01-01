package com.simpleblog;

/**
 * The inline fixture of the decision tests. User 1 (owner@example.com, nick Owner) is the author of post 1101 {@code plan}, a published
 * plain post with the ARCHITECTURE integration, and of post 1102 {@code bare} with none. User 2 (other@example.com) has no right on them.
 * Issue 9001 of post 1101 was raised by the agent {@code architect} as number 1 of its post: its decision 9001 is PENDING, its opinion
 * 9002 is OPINION, and its history is the single CREATE event 9001. Explicit ids are high so that they never meet the identity sequence.
 */
final class DecisionFixtures {

	static final String SQL = """
			insert into tb_user (ID, EMAIL, PROVIDER, REGISTERED_DATE) values
			(1, 'owner@example.com', 'google', '2020-01-01 00:00:00'),
			(2, 'other@example.com', 'google', '2020-01-01 00:00:00');
			insert into tb_user_setting (USER_ID, NICK, IDLE_INTERVAL) values (1, 'Owner', 5), (2, 'Other', 5);
			insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, PUBLISHED_DATETIME, MODIFIED_DATETIME)
			values (1101, 'Plan', 'body', 'plan', 'post', 'publish', 1, '2020-01-01 00:00:00', '2020-01-02 00:00:00', '2020-01-02 00:00:00'),
			(1102, 'Bare', 'body', 'bare', 'post', 'publish', 1, '2020-01-01 00:00:00', '2020-01-02 00:00:00', '2020-01-02 00:00:00');
			insert into tb_post_integration (POST_ID, INTEGRATION_TYPE, CREATED_DATETIME) values
			(1101, 'ARCHITECTURE', '2020-01-03 00:00:00');
			insert into tb_decision_issue (ID, POST_ID, ISSUE_NUMBER, POST_TITLE, QUESTION, AUTHOR_KIND, AUTHOR_ID, AGENT_NAME, CREATED_DATETIME)
			values (9001, 1101, 1, 'Plan', 'Which store?', 'AGENT', 1, 'architect', '2020-01-04 00:00:00');
			insert into tb_decision (ID, ISSUE_ID, CONTENT, RATIONALE, CONTEXT_ANCHOR, CONTEXT_VERSION, STATUS, AUTHOR_KIND, AUTHOR_ID,
			AGENT_NAME, CREATED_DATETIME) values
			(9001, 9001, 'Use MySQL', 'It fits', '## Store', 0, 'PENDING', 'AGENT', 1, 'architect', '2020-01-04 00:00:00'),
			(9002, 9001, 'Or a file', NULL, NULL, NULL, 'OPINION', 'AGENT', 1, 'architect', '2020-01-04 00:00:00');
			insert into tb_decision_event (ID, ISSUE_ID, DECISION_ID, ACTION, CHANNEL, ACTOR_KIND, ACTOR_ID, AGENT_NAME, CREATED_DATETIME)
			values (9001, 9001, 9001, 'CREATE', 'MCP', 'AGENT', 1, 'architect', '2020-01-04 00:00:00');
			""";

	/** Removes what the committed tests insert; the rolled back tests need none. */
	static final String CLEAN = """
			delete from tb_decision_event where issue_id in (select id from tb_decision_issue where post_id in (1101, 1102));
			delete from tb_decision where issue_id in (select id from tb_decision_issue where post_id in (1101, 1102));
			delete from tb_decision_issue where post_id in (1101, 1102);
			delete from tb_post_integration where post_id in (1101, 1102);
			delete from tb_post where id in (1101, 1102);
			delete from tb_user_setting where user_id in (1, 2);
			delete from tb_user where id in (1, 2);
			""";

	private DecisionFixtures() {
	}

}
