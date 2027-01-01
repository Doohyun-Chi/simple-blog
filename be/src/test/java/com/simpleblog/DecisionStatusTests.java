package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;

import com.simpleblog.component.LiveDecisions;
import com.simpleblog.entity.DecisionStatus;
import org.junit.jupiter.api.Test;

/** The moves between decision statuses and the rule of the live decision; no database is needed. */
class DecisionStatusTests {

	@Test
	void aPendingDecisionIsApprovedAndALiveOneIsRevoked() {
		assertThat(DecisionStatus.PENDING.moveTo(DecisionStatus.DECIDED)).contains(DecisionStatus.DECIDED);
		assertThat(DecisionStatus.DECIDED.moveTo(DecisionStatus.REVOKED)).contains(DecisionStatus.REVOKED);
		assertThat(DecisionStatus.APPLIED.moveTo(DecisionStatus.REVOKED)).contains(DecisionStatus.REVOKED);
	}

	@Test
	void aDecisionMovesOnlyAlongTheRules() {
		assertThat(DecisionStatus.DECIDED.moveTo(DecisionStatus.DECIDED)).isEmpty();
		assertThat(DecisionStatus.PENDING.moveTo(DecisionStatus.APPLIED)).isEmpty();
		assertThat(DecisionStatus.REVOKED.moveTo(DecisionStatus.REVOKED)).isEmpty();
		assertThat(DecisionStatus.OPINION.moveTo(DecisionStatus.REVOKED)).isEmpty();
	}

	@Test
	void anAppliedDecisionMovesOnlyFromDecided() {
		assertThat(DecisionStatus.DECIDED.moveTo(DecisionStatus.APPLIED)).contains(DecisionStatus.APPLIED);
		assertThat(DecisionStatus.PENDING.moveTo(DecisionStatus.APPLIED)).isEmpty();
	}

	@Test
	void anUnknownCodeIsRefused() {
		assertThatThrownBy(() -> DecisionStatus.of("GONE")).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void theLiveDecisionIsTheLatestNonOpinionRowWhenItIsLive() {
		List<DecisionStatus> rows = List.of(DecisionStatus.REVOKED, DecisionStatus.PENDING, DecisionStatus.OPINION);
		assertThat(LiveDecisions.of(rows, (status) -> status)).contains(DecisionStatus.PENDING);
	}

	@Test
	void aRevokedLatestDecisionLeavesNoLiveOneAndAnOpinionIsNotADecision() {
		List<DecisionStatus> rows = List.of(DecisionStatus.PENDING, DecisionStatus.REVOKED, DecisionStatus.OPINION);
		Optional<DecisionStatus> live = LiveDecisions.of(rows, (status) -> status);
		assertThat(live).isEmpty();
		assertThat(LiveDecisions.of(List.of(DecisionStatus.OPINION), (status) -> status)).isEmpty();
	}

}
