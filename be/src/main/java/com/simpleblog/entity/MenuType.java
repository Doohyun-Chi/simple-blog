package com.simpleblog.entity;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * The type of one menu item, see be/apispec.yaml {@code MenuItem}. The code is the JSON form, in the template and in the answer.
 * {@link #LOGIN} is either a top-level template item that only a visitor without a session sees, or the answer's replacement, for
 * a visitor, of an item with an anonymous replacement.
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

	/** The type with exactly this code, read from the template; any other value stops the start, as an unknown type is a template error. */
	@JsonCreator
	public static MenuType of(String code) {
		return Arrays.stream(values())
			.filter((type) -> type.code.equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown menu type: " + code));
	}

}
