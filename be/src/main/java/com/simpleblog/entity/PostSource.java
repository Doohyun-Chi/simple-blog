package com.simpleblog.entity;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * {@code TB_POST.MODIFIED_SOURCE}: where the last save of a post came from. The editor and the MCP server act as the same
 * user, so the source is what tells them apart. The code is the stored and the JSON form.
 */
public enum PostSource {

	EDITOR("editor"), MCP("mcp");

	private final String code;

	PostSource(String code) {
		this.code = code;
	}

	@JsonValue
	public String code() {
		return this.code;
	}

	/** The source with exactly this stored code; any other value means a row this application does not know. */
	public static PostSource of(String code) {
		return Arrays.stream(values())
			.filter((source) -> source.code.equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown post source: " + code));
	}

}
