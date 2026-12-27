package com.simpleblog.component;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;
import java.util.regex.Pattern;

import com.simpleblog.component.PostSections.Section;
import com.simpleblog.dto.McpPostDecisions;
import com.simpleblog.dto.McpPostDecisions.Row;
import com.simpleblog.exception.McpToolException;

/**
 * The rows of the Decision Log of a post, as be/mcpapispec.yaml defines it: the section whose heading text is {@code Decision Log}
 * (the last one when several), and the rows of the first table in it. A row's id is the number of its first cell, and a struck
 * through cell still has its number. A row is kept as the line it is written in.
 */
public final class DecisionLog {

	private static final String TITLE = "Decision Log";

	private static final String TABLE_DELIMITER = "|";

	private static final Pattern SEPARATOR = Pattern.compile(Pattern.quote(TABLE_DELIMITER) + "[\\s" + TABLE_DELIMITER + ":-]*-[\\s"
			+ TABLE_DELIMITER + ":-]*");

	private static final Pattern NUMBER = Pattern.compile("\\d{1,18}");

	private DecisionLog() {
	}

	/** The rows asked for: those with an id in {@code ids}, in the order of the table, or those from {@code fromId} on. */
	public static McpPostDecisions answer(String slug, long version, String content, List<Long> ids, Long fromId) {
		PostSections sections = new PostSections(content);
		Section section = logSection(sections);
		String[] lines = sections.textOf(section).split("\r?\n", -1);
		int header = tableStart(lines);
		if (header < 0) {
			throw new McpToolException("The Decision Log has no table, so it has no rows.");
		}
		List<Row> rows = rowsOf(lines, header + 2);
		return new McpPostDecisions(slug, version, section.heading(), lines[header] + "\n" + lines[header + 1],
				selected(rows, ids, fromId), missing(rows, ids, fromId));
	}

	private static Section logSection(PostSections sections) {
		return sections.sections().stream().filter((section) -> titleOf(section.heading()).equals(TITLE))
		                                   .reduce((first, last) -> last)
		                                   .orElseThrow(() -> new McpToolException("The post has no Decision Log, so it has no decisions to read."));
	}

	private static String titleOf(String heading) {
		return heading.replaceFirst("^#+ +", "");
	}

	/** The index of the header line of the first table, the line before its separator line; -1 when there is no table. */
	private static int tableStart(String[] lines) {
		for (int index = 0; index + 1 < lines.length; index++) {
			if (lines[index].startsWith(TABLE_DELIMITER) && SEPARATOR.matcher(lines[index + 1].strip()).matches()) {
				return index;
			}
		}
		return -1;
	}

	/** The rows from {@code from} on, while the lines are table lines; a line whose first cell is no number is not a row. */
	private static List<Row> rowsOf(String[] lines, int from) {
		List<Row> rows = new ArrayList<>();
		for (int index = from; index < lines.length && lines[index].startsWith(TABLE_DELIMITER); index++) {
			String line = lines[index];
			idOf(line).ifPresent((id) -> rows.add(new Row(id, line)));
		}
		return rows;
	}

	private static OptionalLong idOf(String line) {
		int end = line.indexOf(TABLE_DELIMITER, 1);
		if (end < 0) {
			return OptionalLong.empty();
		}
		String cell = line.substring(1, end).strip().replace("~~", "");
		return NUMBER.matcher(cell).matches() ? OptionalLong.of(Long.parseLong(cell)) : OptionalLong.empty();
	}

	private static List<Row> selected(List<Row> rows, List<Long> ids, Long fromId) {
		if (fromId != null) {
			return rows.stream().filter((row) -> row.id() >= fromId)
			                    .toList();
		}
		Set<Long> wanted = Set.copyOf(ids);
		return rows.stream().filter((row) -> wanted.contains(row.id()))
		                    .toList();
	}

	/** The ids asked for that no row has; none when the rows were asked from an id on. */
	private static List<Long> missing(List<Row> rows, List<Long> ids, Long fromId) {
		if (fromId != null) {
			return List.of();
		}
		return ids.stream().distinct()
		                   .filter((id) -> rows.stream().noneMatch((row) -> row.id() == id))
		                   .toList();
	}

}
