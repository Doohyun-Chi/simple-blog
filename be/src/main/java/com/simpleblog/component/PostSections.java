package com.simpleblog.component;

import java.util.ArrayList;
import java.util.List;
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

	/**
	 * The content with the body of the section, the lines after its heading line, replaced by {@code body}. The blank lines that
	 * end the section stay after it, so the section keeps its distance from the next one.
	 */
	public String replaced(Section section, String body) {
		String text = trimmedEnd(lineBreaksOf(body));
		String head = this.content.substring(0, section.headingEnd());
		return head + (text.isEmpty() ? "" : eol() + text) + this.content.substring(section.bodyEnd());
	}

	/** The content with {@code lines} on new lines right after the last non-blank line of the section. */
	public String appended(Section section, String lines) {
		String added = trimmedEnd(lineBreaksOf(lines));
		return this.content.substring(0, section.bodyEnd()) + eol() + added + this.content.substring(section.bodyEnd());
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
