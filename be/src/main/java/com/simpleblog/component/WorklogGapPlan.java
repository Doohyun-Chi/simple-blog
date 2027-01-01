package com.simpleblog.component;

import java.util.List;

/** A gap of a worklog: nobody worked over {@code span}. {@code decisionIds} are the decisions PENDING during it, sorted; empty when none. */
public record WorklogGapPlan(WorklogSpan span, List<Long> decisionIds) {

	/** The reason of the gap is DECISION when a decision was PENDING during it. */
	public boolean waitsForDecision() {
		return !this.decisionIds.isEmpty();
	}

}
