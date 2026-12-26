package com.simpleblog.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * The sections of a post that changed since a version, as be/mcpapispec.yaml's {@code PostChanges}. {@code title} is null when it
 * is the same as in version {@code from}, and so left out of the answer.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record McpPostChanges(String slug, long version, long from, String title, boolean structureChanged, List<Change> changes) {

	/** A section that differs: {@code content} and {@code diagrams} are null for a removed section. */
	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record Change(String heading, String change, String content, List<PostDiagram> diagrams) {
	}

}
