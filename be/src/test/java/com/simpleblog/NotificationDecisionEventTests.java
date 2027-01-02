package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import com.simpleblog.dto.ChangeEvent.DecisionChange;
import com.simpleblog.dto.ChangeEvent.DecisionChanged;
import com.simpleblog.dto.DecisionReplacementInput;
import com.simpleblog.dto.DecisionWriteView;
import com.simpleblog.entity.DecisionActor;
import com.simpleblog.entity.DecisionDraft;
import com.simpleblog.entity.DecisionStatus;
import com.simpleblog.service.DecisionWriteService;
import com.simpleblog.service.DecisionWriteService.StatusChange;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

/**
 * Which decision changes are published (architecture-for-notification, Event Generation). The events are recorded, not delivered: the
 * rule is in what the service publishes. Post 1101 {@code plan} is the owner's (user 1); issue 9001 is the agent's, with PENDING 9001
 * and OPINION 9002. Each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@Transactional
@RecordApplicationEvents
@Sql(statements = DecisionFixtures.SQL)
class NotificationDecisionEventTests {

	private static final long OWNER = 1L;
	private static final long PLAN = 1101L;
	private static final long FIXTURE_ISSUE = 9001L;
	private static final long FIXTURE_DECISION = 9001L;

	@Autowired
	private DecisionWriteService write;

	@Autowired
	private ApplicationEvents events;

	@Test
	void anAgentsIssueIsNotPublished() {
		long before = changes().size();
		this.write.raise(PLAN, "An agent's question", DecisionActor.agent(OWNER, "architect"));
		assertThat(changesFrom(before)).isEmpty();
	}

	@Test
	void aPersonsIssueIsPublishedAsRaised() {
		long before = changes().size();
		this.write.raise(PLAN, "A person's question", DecisionActor.person(OWNER));
		assertThat(changesFrom(before)).containsExactly(DecisionChange.ISSUE_RAISED);
	}

	@Test
	void anAgentsOpinionIsNotPublished() {
		long before = changes().size();
		this.write.addDecision(PLAN, FIXTURE_ISSUE, (post) -> new DecisionDraft(DecisionStatus.OPINION, "agent view", null, null, null),
				DecisionActor.agent(OWNER, "architect"));
		assertThat(changesFrom(before)).isEmpty();
	}

	@Test
	void aPersonsOpinionIsPublished() {
		long before = changes().size();
		this.write.addDecision(PLAN, FIXTURE_ISSUE, (post) -> new DecisionDraft(DecisionStatus.OPINION, "person view", null, null, null),
				DecisionActor.person(OWNER));
		assertThat(changesFrom(before)).containsExactly(DecisionChange.OPINION_ADDED);
	}

	@Test
	void aDirectDecidedByAPersonIsNotPublished() {
		DecisionWriteView raised = this.write.raise(PLAN, "A direct decision", DecisionActor.person(OWNER));
		long before = changes().size();
		this.write.addDecision(PLAN, raised.issueId(), (post) -> new DecisionDraft(DecisionStatus.DECIDED, "decided", null, null, null),
				DecisionActor.person(OWNER));
		assertThat(changesFrom(before)).isEmpty();
	}

	@Test
	void aRevocationWithAReplacementPublishesTheRevocationOnly() {
		this.write.changeStatus(PLAN, FIXTURE_ISSUE, FIXTURE_DECISION, StatusChange.of("PENDING", "DECIDED", null),
				DecisionActor.person(OWNER));
		long before = changes().size();
		this.write.changeStatus(PLAN, FIXTURE_ISSUE, FIXTURE_DECISION,
				StatusChange.of("DECIDED", "REVOKED", new DecisionReplacementInput("replacement", null, null)),
				DecisionActor.person(OWNER));
		assertThat(changesFrom(before)).containsExactly(DecisionChange.REVOKED);
	}

	private List<DecisionChange> changes() {
		return this.events.stream(DecisionChanged.class).map(DecisionChanged::change).toList();
	}

	private List<DecisionChange> changesFrom(long before) {
		return changes().subList((int) before, changes().size());
	}

}
