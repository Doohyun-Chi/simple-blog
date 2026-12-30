package com.simpleblog.component;

/** The arguments of the comment tools: commentId, comment and resolved (be/mcpapispec.yaml). The slug is {@link PostKeyArgument#SLUG}. */
public enum CommentArgument implements McpArgument {

	COMMENT_ID("commentId"),
	COMMENT("comment"),
	RESOLVED("resolved");

	private final String code;

	CommentArgument(String code) {
		this.code = code;
	}

	@Override
	public String code() {
		return this.code;
	}

}
