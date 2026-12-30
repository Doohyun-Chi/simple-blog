package com.simpleblog.entity;

import com.fasterxml.jackson.annotation.JsonValue;

/** {@code TB_POST_INLINE_COMMENT.AUTHOR_KIND}: who wrote an inline comment, the signed-in user or an agent acting with a user's MCP key. */
public enum AuthorKind {

	USER, AGENT;

	@JsonValue
	public String code() {
		return name();
	}

	public static AuthorKind of(String code) {
		return valueOf(code);
	}

}
