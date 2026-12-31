package com.simpleblog.entity;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * {@code TB_POST.STATUS}: every row is a draft, published or private, no other status is stored. The code is the stored and the JSON form.
 */
public enum PostStatus {

	DRAFT("draft", true), PUBLISH("publish", true), PRIVATE("private", true);

	private final String code;

	private final boolean settable;

	PostStatus(String code, boolean settable) {
		this.code = code;
		this.settable = settable;
	}

	@JsonValue
	public String code() {
		return this.code;
	}

	/**
	 * Whether the web API may set it when creating or updating a post. The MCP tools never send a status, so they cannot set
	 * private (see McpPostTools). Whether the place of the post allows it is checked by the service.
	 */
	public boolean settable() {
		return this.settable;
	}

	/**
	 * Whether a post may move from this status to the target: a post in a circle moves between draft and private, a post in no
	 * circle between draft and publish (architecture-for-circle #140). The same status is always a move to itself.
	 */
	public boolean reachableIn(PostStatus target, boolean inCircle) {
		PostStatus published = inCircle ? PRIVATE : PUBLISH;
		return this == target || (this == DRAFT && target == published) || (this == published && target == DRAFT);
	}

	/**
	 * Whether a new post may have this status in its place: publish only in no circle, private only in a circle (#140). A draft fits
	 * both.
	 */
	public boolean fitsPlace(boolean inCircle) {
		return this == DRAFT || (this == PRIVATE) == inCircle;
	}

	/** The status with exactly this stored code; any other value means a row this application does not know. */
	public static PostStatus of(String code) {
		return Arrays.stream(values())
			.filter((status) -> status.code.equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown post status: " + code));
	}

}
