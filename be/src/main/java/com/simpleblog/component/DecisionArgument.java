package com.simpleblog.component;

/** The arguments that choose the rows of a Decision Log: ids or fromId, exactly one. */
public enum DecisionArgument implements McpArgument {

	IDS("ids"),
	FROM_ID("fromId");

	private final String code;

	DecisionArgument(String code) {
		this.code = code;
	}

	@Override
	public String code() {
		return this.code;
	}

}
