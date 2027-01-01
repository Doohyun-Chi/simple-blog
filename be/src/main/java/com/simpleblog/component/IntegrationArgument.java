package com.simpleblog.component;

/** The argument of the MCP tools that connect integrations to a post: {@code integrations}, an array of IntegrationType codes. */
public enum IntegrationArgument implements McpArgument {

	INTEGRATIONS("integrations");

	private final String code;

	IntegrationArgument(String code) {
		this.code = code;
	}

	@Override
	public String code() {
		return this.code;
	}

}
