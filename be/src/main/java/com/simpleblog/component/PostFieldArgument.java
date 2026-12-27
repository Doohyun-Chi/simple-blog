package com.simpleblog.component;

/** The arguments that carry the text of a post: title, content and hashTags. */
public enum PostFieldArgument implements McpArgument {

	TITLE("title"),
	CONTENT("content"),
	HASH_TAGS("hashTags");

	private final String code;

	PostFieldArgument(String code) {
		this.code = code;
	}

	@Override
	public String code() {
		return this.code;
	}

}
