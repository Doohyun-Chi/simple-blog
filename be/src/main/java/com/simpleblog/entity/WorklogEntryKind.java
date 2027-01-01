package com.simpleblog.entity;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * The kind of an interval of a worklog: AGENT, HUMAN, or STALLED for a gap made at the completion.
 * Stored as its code, see WorklogEntryKindConverter.
 */
public enum WorklogEntryKind {

	AGENT, HUMAN, STALLED;

	@JsonValue
	public String code() {
		return name();
	}

	public static WorklogEntryKind of(String code) {
		return Arrays.stream(values())
			.filter((value) -> value.name().equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown WorklogEntryKind: " + code));
	}

}
