package com.simpleblog.entity;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * What an entry rests on: a COMMIT, a PR, or a DECISION.
 * Stored as its code, see WorklogRefKindConverter.
 */
public enum WorklogRefKind {

	COMMIT, PR, DECISION;

	@JsonValue
	public String code() {
		return name();
	}

	public static WorklogRefKind of(String code) {
		return Arrays.stream(values())
			.filter((value) -> value.name().equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown WorklogRefKind: " + code));
	}

}
