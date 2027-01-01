package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import com.simpleblog.dto.DecisionReplacementInput;
import com.simpleblog.dto.DecisionWriteView;
import com.simpleblog.entity.DecisionActor;
import com.simpleblog.entity.DecisionDraft;
import com.simpleblog.entity.DecisionStatus;
import com.simpleblog.service.DecisionWriteService;
import com.simpleblog.service.DecisionWriteService.StatusChange;
import com.simpleblog.service.DecisionWriteService.SyncInput;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

/**
 * The status each event stores: the status of its decision right after the event, null for the raising of an issue. A revoked decision
 * that was waiting for a person and one the agent decided alone are told apart by their CREATE events. Inline fixture, rolled back.
 */
@SpringBootTest
@Transactional
@Sql(statements = DecisionFixtures.SQL)
class DecisionEventStatusTests {

	private static final long OWNER = 1L;
	private static final long PLAN = 1101L;
	private static final long FIXTURE_ISSUE = 9001L;
	private static final long FIXTURE_DECISION = 9001L;

	@Autowired
	private DecisionWriteService write;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void eachActionStoresTheStatusOfItsDecisionRightAfterIt() {
		DecisionActor person = DecisionActor.person(OWNER);
		long approve = this.write.changeStatus(PLAN, FIXTURE_ISSUE, FIXTURE_DECISION, StatusChange.of("PENDING", "DECIDED", null),
				person).eventId();
		long apply = this.write.apply(PLAN, FIXTURE_DECISION, person).eventId();
		long sync = this.write.sync(PLAN, FIXTURE_ISSUE, new SyncInput(FIXTURE_DECISION, "## Store", 0L), person).eventId();
		long revoke = this.write.changeStatus(PLAN, FIXTURE_ISSUE, FIXTURE_DECISION, StatusChange.of("APPLIED", "REVOKED", null),
				person).eventId();
		assertThat(statusOf(approve)).isEqualTo("DECIDED");
		assertThat(statusOf(apply)).isEqualTo("APPLIED");
		assertThat(statusOf(sync)).isEqualTo("APPLIED");
		assertThat(statusOf(revoke)).isEqualTo("REVOKED");
	}

	@Test
	void theRaisingOfAnIssueStoresNoStatus() {
		DecisionWriteView raised = this.write.raise(PLAN, "Which cache?", DecisionActor.agent(OWNER, "architect"));
		assertThat(statusOf(raised.eventId())).isNull();
	}

	@Test
	void aCreateEventStoresTheStatusOfThePendingDecisionDecisionOpinionAndReplacement() {
		DecisionActor agent = DecisionActor.agent(OWNER, "architect");
		DecisionActor person = DecisionActor.person(OWNER);
		long issue = this.write.raise(PLAN, "Which store?", agent).issueId();
		long waiting = this.write.addDecision(PLAN, issue, (post) -> draft(DecisionStatus.PENDING), agent).eventId();
		long opinion = this.write.addDecision(PLAN, issue, (post) -> draft(DecisionStatus.OPINION), agent).eventId();
		assertThat(statusOf(waiting)).isEqualTo("PENDING");
		assertThat(statusOf(opinion)).isEqualTo("OPINION");
		DecisionWriteView revoked = this.write.changeStatus(PLAN, issue, decisionOf(issue, DecisionStatus.PENDING),
				StatusChange.of("PENDING", "REVOKED", null), person);
		assertThat(statusOf(revoked.eventId())).isEqualTo("REVOKED");
		DecisionWriteView replaced = this.write.addDecision(PLAN, issue, (post) -> draft(DecisionStatus.DECIDED), agent);
		DecisionWriteView replacement = this.write.changeStatus(PLAN, issue, replaced.decisionId(),
				StatusChange.of("DECIDED", "REVOKED", new DecisionReplacementInput("Use Postgres", null, null)), person);
		assertThat(statusOf(replacement.eventId())).isEqualTo("DECIDED");
	}

	@Test
	void aPendingAndAnAgentDecidedDecisionThatAreBothRevokedAreToldApartByTheirCreateEvents() {
		DecisionActor agent = DecisionActor.agent(OWNER, "architect");
		DecisionActor person = DecisionActor.person(OWNER);
		long waitingIssue = this.write.raise(PLAN, "Which cache?", agent).issueId();
		DecisionWriteView waiting = this.write.addDecision(PLAN, waitingIssue, (post) -> draft(DecisionStatus.PENDING), agent);
		this.write.changeStatus(PLAN, waitingIssue, waiting.decisionId(), StatusChange.of("PENDING", "REVOKED", null), person);

		long decidedIssue = this.write.raise(PLAN, "Which queue?", agent).issueId();
		DecisionWriteView decided = this.write.addDecision(PLAN, decidedIssue, (post) -> draft(DecisionStatus.DECIDED), agent);
		this.write.changeStatus(PLAN, decidedIssue, decided.decisionId(), StatusChange.of("DECIDED", "REVOKED", null), person);

		assertThat(statusOf(waiting.eventId())).isEqualTo("PENDING");
		assertThat(statusOf(decided.eventId())).isEqualTo("DECIDED");
	}

	private String statusOf(long eventId) {
		return this.jdbcTemplate.queryForObject("select status from tb_decision_event where id = ?", String.class, eventId);
	}

	private long decisionOf(long issueId, DecisionStatus status) {
		return this.jdbcTemplate.queryForObject("select id from tb_decision where issue_id = ? and status = ?", Long.class, issueId,
				status.name());
	}

	private static DecisionDraft draft(DecisionStatus status) {
		return new DecisionDraft(status, "Use Redis", null, null, null);
	}

}
