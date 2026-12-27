package com.simpleblog.component;

/** The arguments of a list of posts: query and limit. */
public enum ListArgument implements McpArgument {

	QUERY("query"),
	LIMIT("limit");

	private final String code;

	ListArgument(String code) {
		this.code = code;
	}

	@Override
	public String code() {
		return this.code;
	}

}
