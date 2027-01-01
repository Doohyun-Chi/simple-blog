package com.simpleblog.entity;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * The stage of the work an entry records.
 * Stored as its code, see WorklogStageConverter.
 */
public enum WorklogStage {

	DESIGN, SPEC, BE, FE, REVIEW, FIX, USER_CHECK, RELEASE, RETRO;

	@JsonValue
	public String code() {
		return name();
	}

	public static WorklogStage of(String code) {
		return Arrays.stream(values())
			.filter((value) -> value.name().equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown WorklogStage: " + code));
	}

}
