package com.simpleblog.dto;

import java.util.List;

import com.simpleblog.component.PostSections;

/** The sections of a post in order with the version of the whole post, as be/mcpapispec.yaml's {@code PostSectionStructure}. */
public record McpPostSectionStructure(String slug, long version, List<Entry> sections) {

	/** A section: its heading line, the number of {@code #} of it and the characters of the section. */
	public record Entry(String heading, int level, int length) {
	}

	public static McpPostSectionStructure of(String slug, long version, PostSections sections) {
		List<Entry> entries = sections.sections()
			.stream()
			.map((section) -> new Entry(section.heading(), section.level(), section.length()))
			.toList();
		return new McpPostSectionStructure(slug, version, entries);
	}

}
