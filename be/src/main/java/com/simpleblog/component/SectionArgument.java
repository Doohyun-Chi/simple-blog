package com.simpleblog.component;

/** The arguments that name a section and how it changes: heading, mode and newHeading. */
public enum SectionArgument implements McpArgument {

	HEADING("heading"),
	MODE("mode"),
	NEW_HEADING("newHeading");

	private final String code;

	SectionArgument(String code) {
		this.code = code;
	}

	@Override
	public String code() {
		return this.code;
	}

}
