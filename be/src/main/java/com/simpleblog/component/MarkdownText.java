package com.simpleblog.component;

/**
 * Escapes a name (a post title, a circle name, a nick) for the Markdown of a notification, so it stays text: it cannot make a link,
 * an image or an emphasis. This is the only escape of the notification messages (architecture-for-notification, ADR #3). Whitespace
 * is folded to single spaces, so a name cannot break the line of its message. The rule is approved in issue #15 (decision 21).
 */
public final class MarkdownText {

	private static final String SPECIAL = "\\`*_{}[]()#+-.!|<>&~";

	private MarkdownText() {
	}

	/** The text with each special character backslash-escaped and its whitespace folded; null reads as empty. */
	public static String escape(String text) {
		if (text == null) {
			return "";
		}
		String folded = text.replaceAll("\\s+", " ").trim();
		StringBuilder escaped = new StringBuilder(folded.length());
		for (char c : folded.toCharArray()) {
			if (SPECIAL.indexOf(c) >= 0) {
				escaped.append('\\');
			}
			escaped.append(c);
		}
		return escaped.toString();
	}

}
