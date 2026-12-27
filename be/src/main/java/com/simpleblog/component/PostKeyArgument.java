package com.simpleblog.component;

/** The arguments that name a post and its version: slug, newSlug and baseVersion. */
public enum PostKeyArgument implements McpArgument {

	SLUG("slug"),
	NEW_SLUG("newSlug"),
	BASE_VERSION("baseVersion");

	private final String code;

	PostKeyArgument(String code) {
		this.code = code;
	}

	@Override
	public String code() {
		return this.code;
	}

}
