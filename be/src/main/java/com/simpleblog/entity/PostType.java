package com.simpleblog.entity;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * {@code TB_POST.TYPE}: every row is a post, a page or a template, no other type is stored. The code is the stored and the JSON
 * form, and also the first segment of the reader's path. A template is the starting point of new posts; it is never listed, and
 * TB_POST_TEMPLATE holds what its list shows.
 */
public enum PostType {

	POST("post", true, true), PAGE("page", false, true), TEMPLATE("template", true, false);

	private final String code;

	private final boolean likable;

	private final boolean shareable;

	PostType(String code, boolean likable, boolean shareable) {
		this.code = code;
		this.likable = likable;
		this.shareable = shareable;
	}

	@JsonValue
	public String code() {
		return this.code;
	}

	/** Whether a row of this type may be liked, once it is not a draft: a post or a template, never a page. */
	public boolean likable() {
		return this.likable;
	}

	/** Whether a published row of this type has a share page and share buttons: a post or a page, never a template. */
	public boolean shareable() {
		return this.shareable;
	}

	/** The type with exactly this stored code; any other value means a row this application does not know. */
	public static PostType of(String code) {
		return Arrays.stream(values())
			.filter((type) -> type.code.equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown post type: " + code));
	}

}
