package com.simpleblog.entity;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * The type of one menu item, see be/apispec.yaml {@code MenuItem}. The code is the JSON form, in the template and in the answer.
 * {@link #LOGIN} only appears in the answer, for a visitor without a session, in place of an item with an anonymous replacement.
 */
public enum MenuType {

	URI("uri"), SLUG("slug"), COLLECTION("collection"), LOGIN("login");

	private final String code;

	MenuType(String code) {
		this.code = code;
	}

	@JsonValue
	public String code() {
		return this.code;
	}

	/** The type with exactly this code; any other value is a menu template this application does not know. */
	public static MenuType of(String code) {
		return Arrays.stream(values())
			.filter((type) -> type.code.equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown menu type: " + code));
	}

}
