package com.simpleblog.component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import com.simpleblog.exception.McpToolException;

/**
 * The sections of the Markdown content of a post, as be/mcpapispec.yaml defines them: an ATX heading line that starts at
 * column 0 (one to six {@code #}, a space, the text) through the line before the next heading with as many {@code #} or
 * fewer, so a section holds its subsections. A section is named by its heading line without trailing whitespace. Lines in a
 * fenced block are never headings and Setext headings are not recognized.
 */
public final class PostSections {

	private static final Pattern HEADING = Pattern.compile("(#{1,6}) \\S.*");

	private static final Pattern FENCE = Pattern.compile(" {0,3}(`{3,}|~{3,})(.*)");

	/**
	 * One section. {@code start} is where its heading line starts, {@code headingEnd} where that line's text ends, {@code end}
	 * where the section ends and {@code bodyEnd} where the last non-blank line of it, subsections included, ends.
	 */
	public record Section(String heading, int level, int start, int headingEnd, int end, int bodyEnd) {

		/** The characters of the section from its heading line to its end. */
		public int length() {
			return this.end - this.start;
		}

	}

	private final String content;

	private final List<Section> sections;

	private final String lineBreak;

	public PostSections(String content) {
		this.content = content;
		this.sections = listOfSections(content);
		this.lineBreak = lineBreakOf(content);
	}

	public List<Section> sections() {
		return this.sections;
	}

	public List<String> listOfHeadings() {
		return this.sections.stream().map(Section::heading).toList();
	}

	/** The section with exactly this name; none or more than one is refused with the names of the headings. */
	public Section named(String heading) {
		if (this.sections.isEmpty()) {
			throw new McpToolException("The content has no heading, so it has no sections: change it with update_post");
		}
		List<Section> found = this.sections.stream().filter((section) -> section.heading().equals(heading)).toList();
		if (found.size() != 1) {
			String problem = found.isEmpty() ? "No heading is named '" : "More than one heading is named '";
			throw new McpToolException(problem + heading + "'. The headings are: " + quoted(listOfHeadings()));
		}
		return found.get(0);
	}

	/** The Markdown of the section from its heading line to its end. */
	public String textOf(Section section) {
		return this.content.substring(section.start(), section.end());
	}

	/** The Markdown of the section from its heading line to the line before the next heading of any level, without its subsections. */
	public String ownTextOf(Section section) {
		int index = this.sections.indexOf(section);
		int end = index + 1 < this.sections.size() ? this.sections.get(index + 1).start() : this.content.length();
		return trimmedEnd(this.content.substring(section.start(), end));
	}

	/**
	 * The content with the body of the section, the lines after its heading line, replaced by {@code body}. The blank lines that
	 * end the section stay after it, so the section keeps its distance from the next one.
	 */
	public String replaced(Section section, String body) {
		String text = trimmedEnd(lineBreaksOf(body));
		String head = this.content.substring(0, section.headingEnd());
		return head + (text.isEmpty() ? "" : eol() + text) + this.content.substring(section.bodyEnd());
	}

	/**
	 * The content with the section changed by {@code mode} and, when {@code newHeading} is given, its heading line replaced. Only
	 * the section changes: every heading in {@code content} must be deeper than the section, the new heading is one of the level of
	 * the section, the headings before and after the section must come out as they went in, and no name may be held by more
	 * headings than before, so every section can still be addressed by its name.
	 */
	public String edited(Section section, SectionMode mode, String content, String newHeading) {
		String name = newHeading == null ? null : checkedName(section, newHeading);
		checkDeeperHeadings(section, content);
		String result = mode.apply(this, section, content);
		if (name != null) {
			result = result.substring(0, section.start()) + name + result.substring(section.headingEnd());
		}
		List<String> now = new PostSections(result).listOfHeadings();
		checkOutsideUnchanged(section, now);
		checkNoNewDuplicate(now);
		return result;
	}

	/** The content with {@code lines} on new lines right after the last non-blank line of the section. */
	public String appended(Section section, String lines) {
		String added = trimmedEnd(lineBreaksOf(lines));
		return this.content.substring(0, section.bodyEnd()) + eol() + added + this.content.substring(section.bodyEnd());
	}

	private String checkedName(Section section, String newHeading) {
		String name = newHeading.stripTrailing();
		Matcher matcher = HEADING.matcher(name);
		if (!matcher.matches() || matcher.group(1).length() != section.level()) {
			throw new McpToolException("newHeading must be one heading line of the level of the section, such as '"
					+ "#".repeat(section.level()) + " Name': another level changes the sibling sections, which only update_post can do");
		}
		return name;
	}

	private void checkDeeperHeadings(Section section, String content) {
		new PostSections(content).sections()
			.stream()
			.filter((heading) -> heading.level() <= section.level())
			.findFirst()
			.ifPresent((heading) -> {
				throw new McpToolException("The content has the heading '" + heading.heading() + "', which is not deeper than the section '"
						+ section.heading() + "'. Only headings deeper than the section are allowed; change the other headings with update_post");
			});
	}

	private void checkOutsideUnchanged(Section section, List<String> now) {
		List<String> before = listOfHeadingsWhere((other) -> other.start() < section.start());
		List<String> after = listOfHeadingsWhere((other) -> other.start() >= section.end());
		boolean kept = now.size() > before.size() + after.size() && now.subList(0, before.size()).equals(before)
				&& now.subList(now.size() - after.size(), now.size()).equals(after);
		if (!kept) {
			throw new McpToolException("The content would change the headings outside the section, for example with a fenced block "
					+ "that is not closed. Close it, or change the structure with update_post");
		}
	}

	/** Refuses the first name in {@code now} that more than one heading holds and that did not have more than one before. */
	private void checkNoNewDuplicate(List<String> now) {
		Set<String> had = namesHeldTwice(listOfHeadings());
		namesHeldTwice(now).stream().filter((name) -> !had.contains(name)).findFirst().ifPresent((name) -> {
			throw new McpToolException("The heading '" + name + "' is already used by another heading of the post, so a section could no "
					+ "longer be addressed by that name. Use another name");
		});
	}

	private static Set<String> namesHeldTwice(List<String> headings) {
		Set<String> seen = new HashSet<>();
		Set<String> twice = new LinkedHashSet<>();
		headings.stream().filter((heading) -> !seen.add(heading)).forEach(twice::add);
		return twice;
	}

	private List<String> listOfHeadingsWhere(Predicate<Section> test) {
		return this.sections.stream().filter(test).map(Section::heading).toList();
	}

	private String eol() {
		return this.lineBreak == null ? "\n" : this.lineBreak;
	}

	private String lineBreaksOf(String text) {
		return text.replace("\r\n", "\n").replace("\n", eol());
	}

	private static String trimmedEnd(String text) {
		int end = text.length();
		while (end > 0 && (text.charAt(end - 1) == '\n' || text.charAt(end - 1) == '\r')) {
			end--;
		}
		return text.substring(0, end);
	}

	private static String quoted(List<String> headings) {
		return String.join(", ", headings.stream().map((heading) -> "'" + heading + "'").toList());
	}

	private static String lineBreakOf(String content) {
		int newline = content.indexOf('\n');
		if (newline < 0) {
			return null;
		}
		return newline > 0 && content.charAt(newline - 1) == '\r' ? "\r\n" : "\n";
	}

	private record Mark(int start, int textEnd, int level, String name) {
	}

	private static List<Section> listOfSections(String content) {
		List<Mark> marks = listOfMarks(content);
		return IntStream.range(0, marks.size()).mapToObj((index) -> sectionOf(content, marks, index)).toList();
	}

	private static List<Mark> listOfMarks(String content) {
		List<Mark> marks = new ArrayList<>();
		String fence = null;
		for (int start = 0; start < content.length();) {
			int textEnd = textEndOf(content, start);
			String line = content.substring(start, textEnd);
			fence = fenceAfter(fence, line);
			if (fence == null && HEADING.matcher(line).matches()) {
				marks.add(new Mark(start, textEnd, line.indexOf(' '), line.stripTrailing()));
			}
			start = nextLineOf(content, textEnd);
		}
		return marks;
	}

	private static Section sectionOf(String content, List<Mark> marks, int index) {
		Mark mark = marks.get(index);
		int end = marks.stream()
			.skip(index + 1L)
			.filter((next) -> next.level() <= mark.level())
			.mapToInt(Mark::start)
			.findFirst()
			.orElse(content.length());
		return new Section(mark.name(), mark.level(), mark.start(), mark.textEnd(), end, bodyEndOf(content, mark.textEnd(), end));
	}

	/** Where the last non-blank line between {@code from} and {@code end} ends, or {@code from} when every line there is blank. */
	private static int bodyEndOf(String content, int from, int end) {
		int bodyEnd = from;
		for (int start = nextLineOf(content, from); start < end;) {
			int textEnd = textEndOf(content, start);
			if (!content.substring(start, textEnd).isBlank()) {
				bodyEnd = textEnd;
			}
			start = nextLineOf(content, textEnd);
		}
		return bodyEnd;
	}

	/**
	 * The fence still open after this line, given the fence open before it: its marker (the character repeated) when the line
	 * opens one or keeps one open, null when no fence is open.
	 */
	private static String fenceAfter(String open, String line) {
		Matcher matcher = FENCE.matcher(line);
		if (!matcher.matches()) {
			return open;
		}
		String marker = matcher.group(1);
		if (open == null) {
			return marker.charAt(0) == '`' && matcher.group(2).contains("`") ? null : marker;
		}
		boolean closes = marker.charAt(0) == open.charAt(0) && marker.length() >= open.length() && matcher.group(2).isBlank();
		return closes ? null : open;
	}

	/** Where the text of the line that starts at {@code start} ends, before its line break. */
	private static int textEndOf(String content, int start) {
		int newline = content.indexOf('\n', start);
		if (newline < 0) {
			return content.length();
		}
		return newline > start && content.charAt(newline - 1) == '\r' ? newline - 1 : newline;
	}

	private static int nextLineOf(String content, int textEnd) {
		if (textEnd >= content.length()) {
			return content.length();
		}
		return content.charAt(textEnd) == '\r' ? textEnd + 2 : textEnd + 1;
	}

}
