package com.simpleblog.service;

import java.util.Optional;

import com.simpleblog.component.LiveDecisions;
import com.simpleblog.dto.DecisionIssueView;
import com.simpleblog.dto.DecisionView;
import com.simpleblog.entity.DecisionStatus;
import com.simpleblog.exception.InvalidDecisionException;

/**
 * The filters of the MCP list of issues. ALL lists every issue; PENDING an issue whose live decision waits for a person; UNSYNCED an
 * issue with nothing to write back into the document: its live decision is APPLIED and not the recorded one, or the recorded one is
 * REVOKED.
 */
public enum DecisionFilter {

	ALL("all"), PENDING("pending"), UNSYNCED("unsynced");

	private final String code;

	DecisionFilter(String code) {
		this.code = code;
	}

	/** The filter with this code; a missing one is ALL, an unknown one is refused. */
	public static DecisionFilter of(String code) {
		if (code == null) {
			return ALL;
		}
		for (DecisionFilter filter : values()) {
			if (filter.code.equals(code)) {
				return filter;
			}
		}
		throw new InvalidDecisionException("filter must be all, pending or unsynced");
	}

	public boolean matches(DecisionIssueView issue) {
		return switch (this) {
			case ALL -> true;
			case PENDING -> liveOf(issue).map((live) -> live.status() == DecisionStatus.PENDING).orElse(false);
			case UNSYNCED -> unsynced(issue);
		};
	}

	private static boolean unsynced(DecisionIssueView issue) {
		Long recorded = issue.synced() == null ? null : issue.synced().decisionId();
		boolean appliedElsewhere = liveOf(issue).filter((live) -> live.status() == DecisionStatus.APPLIED)
			.filter((live) -> !live.id().equals(recorded))
			.isPresent();
		boolean recordedRevoked = issue.decisions().stream()
			.anyMatch((row) -> row.id().equals(recorded) && row.status() == DecisionStatus.REVOKED);
		return appliedElsewhere || recordedRevoked;
	}

	private static Optional<DecisionView> liveOf(DecisionIssueView issue) {
		return LiveDecisions.of(issue.decisions(), DecisionView::status);
	}

}
