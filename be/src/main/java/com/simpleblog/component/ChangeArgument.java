package com.simpleblog.component;

/** The argument that says the version the client last read: sinceVersion. */
public enum ChangeArgument implements McpArgument {

	SINCE_VERSION("sinceVersion");

	private final String code;

	ChangeArgument(String code) {
		this.code = code;
	}

	@Override
	public String code() {
		return this.code;
	}

}
