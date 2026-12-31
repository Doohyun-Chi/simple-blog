package com.simpleblog.entity;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonValue;

/** {@code TB_CIRCLE_MEMBER.ROLE}: a Captain manages the circle, a Crew member is an ordinary member. The code is the stored and the JSON form. */
public enum CircleRole {

	CAPTAIN("CAPTAIN"), CREW("CREW");

	private final String code;

	CircleRole(String code) {
		this.code = code;
	}

	@JsonValue
	public String code() {
		return this.code;
	}

	/** The role with exactly this stored code; any other value means a row this application does not know. */
	public static CircleRole of(String code) {
		return Arrays.stream(values())
			.filter((role) -> role.code.equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown circle role: " + code));
	}

}
