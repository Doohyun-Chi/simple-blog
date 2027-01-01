package com.simpleblog.entity;

import com.fasterxml.jackson.annotation.JsonValue;

/** {@code TB_DECISION_EVENT.ACTION}: what an event recorded. SYNC records the document being updated and changes no status. */
public enum DecisionAction {

	CREATE, APPROVE, REVOKE, APPLY, SYNC;

	@JsonValue
	public String code() {
		return name();
	}

	public static DecisionAction of(String code) {
		return valueOf(code);
	}

	/** The event of a move of a decision to {@code target}: an approval, a revocation or an apply. */
	public static DecisionAction movingTo(DecisionStatus target) {
		return switch (target) {
			case DECIDED -> APPROVE;
			case REVOKED -> REVOKE;
			case APPLIED -> APPLY;
			default -> throw new IllegalArgumentException("No event moves a decision to " + target);
		};
	}

}
