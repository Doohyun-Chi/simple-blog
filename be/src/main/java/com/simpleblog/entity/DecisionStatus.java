package com.simpleblog.entity;

import java.util.Arrays;
import java.util.Optional;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * {@code TB_DECISION.STATUS}: where a decision or an opinion stands. The moves between the statuses are decided here, by
 * {@link #moveTo}; a service asks this enum and does not compare the statuses itself. An OPINION never moves.
 */
public enum DecisionStatus {

	PENDING, DECIDED, APPLIED, REVOKED, OPINION;

	@JsonValue
	public String code() {
		return name();
	}

	public static DecisionStatus of(String code) {
		return Arrays.stream(values())
			.filter((status) -> status.name().equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown decision status: " + code));
	}

	/** Whether this decision is in force: it is not an opinion and it is not revoked. */
	public boolean isLive() {
		return this == PENDING || this == DECIDED || this == APPLIED;
	}

	/**
	 * The status after a move to {@code target}, or empty when the move is not allowed: a PENDING decision is approved to DECIDED, a
	 * live one is revoked to REVOKED, and a DECIDED one is applied to APPLIED.
	 */
	public Optional<DecisionStatus> moveTo(DecisionStatus target) {
		return switch (target) {
			case DECIDED -> this == PENDING ? Optional.of(DECIDED) : Optional.empty();
			case REVOKED -> isLive() ? Optional.of(REVOKED) : Optional.empty();
			case APPLIED -> this == DECIDED ? Optional.of(APPLIED) : Optional.empty();
			default -> Optional.empty();
		};
	}

}
