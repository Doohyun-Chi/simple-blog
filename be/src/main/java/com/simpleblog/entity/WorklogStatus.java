package com.simpleblog.entity;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * The status of a worklog: OPEN while work may be recorded, COMPLETED once a person has decided it.
 * Stored as its code, see WorklogStatusConverter.
 */
public enum WorklogStatus {

	OPEN, COMPLETED;

	@JsonValue
	public String code() {
		return name();
	}

	public static WorklogStatus of(String code) {
		return Arrays.stream(values())
			.filter((value) -> value.name().equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown WorklogStatus: " + code));
	}

}
