package com.simpleblog.entity;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Why nobody worked in a gap: waiting for a decision, for the approval of a push or merge, for a check, or for a review.
 * Stored as its code, see StallReasonConverter.
 */
public enum StallReason {

	DECISION, APPROVAL, CHECK, REVIEW;

	@JsonValue
	public String code() {
		return name();
	}

	public static StallReason of(String code) {
		return Arrays.stream(values())
			.filter((value) -> value.name().equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown StallReason: " + code));
	}

}
