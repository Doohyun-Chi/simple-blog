package com.simpleblog.dto;

import java.util.List;

/**
 * The rows of the Decision Log of a post, as be/mcpapispec.yaml's {@code PostDecisions}: the header and separator lines of its
 * table, the rows asked for and the ids that no row has.
 */
public record McpPostDecisions(String slug, long version, String heading, String header, List<Row> rows, List<Long> missing) {

	/** A row of the table: its id and the line of it as written. */
	public record Row(long id, String row) {
	}

}
