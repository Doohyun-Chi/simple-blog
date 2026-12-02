package com.simpleblog.component;

import java.util.Arrays;

import com.simpleblog.exception.McpException;

/** How {@code update_post_section} of be/mcpapispec.yaml changes a section: its body is replaced, or lines are appended to it. */
public enum SectionMode {

	REPLACE("replace") {
		@Override
		public String apply(PostSections sections, PostSections.Section section, String content) {
			return sections.replaced(section, content);
		}
	},
	APPEND("append") {
		@Override
		public String apply(PostSections sections, PostSections.Section section, String content) {
			return sections.appended(section, content);
		}
	};

	private final String code;

	SectionMode(String code) {
		this.code = code;
	}

	public String code() {
		return this.code;
	}

	/** The content of {@code sections} with {@code content} put into the section the way this mode says. */
	public abstract String apply(PostSections sections, PostSections.Section section, String content);

	/** The mode with exactly this code; any other value is invalid params. */
	public static SectionMode of(String code) {
		return Arrays.stream(values())
			.filter((mode) -> mode.code.equals(code))
			.findFirst()
			.orElseThrow(() -> McpException.invalidParams("mode must be replace or append"));
	}

}
