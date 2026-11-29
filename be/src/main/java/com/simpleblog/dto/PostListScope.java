package com.simpleblog.dto;

import java.util.Arrays;

import com.simpleblog.exception.InvalidPostQueryException;

/**
 * The {@code scope} parameter of {@code GET /public/api/v1/posts}: the published posts plus the viewer's own, or the viewer's
 * own only, whatever their status.
 */
public enum PostListScope {

	ALL("all"), MINE("mine");

	private final String value;

	PostListScope(String value) {
		this.value = value;
	}

	/** The scope with exactly this spec name; anything else is rejected. */
	public static PostListScope of(String value) {
		return Arrays.stream(values())
			.filter((scope) -> scope.value.equals(value))
			.findFirst()
			.orElseThrow(() -> new InvalidPostQueryException("Unknown scope: " + value));
	}

	/** Whether only the viewer's own posts are listed. */
	public boolean mine() {
		return this == MINE;
	}

}
