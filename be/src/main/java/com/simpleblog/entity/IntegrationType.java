package com.simpleblog.entity;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * {@code TB_POST_INTEGRATION.INTEGRATION_TYPE}: an extra feature connected to a post or a template. The code is the stored and the
 * JSON form. Only ARCHITECTURE exists for now; a later kind is added here, and the rules of a kind are read from this enum.
 */
public enum IntegrationType {

	ARCHITECTURE("ARCHITECTURE");

	private final String code;

	IntegrationType(String code) {
		this.code = code;
	}

	@JsonValue
	public String code() {
		return this.code;
	}

	/** Whether the integration supports architecture decisions: the decision records of a post with it, and their tools. */
	public boolean supportsDecisions() {
		return this == ARCHITECTURE;
	}

	/** The integration with exactly this stored code; any other value means a row this application does not know. */
	public static IntegrationType of(String code) {
		return Arrays.stream(values())
			.filter((type) -> type.code.equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown integration: " + code));
	}

}
