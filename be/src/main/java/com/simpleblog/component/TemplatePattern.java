package com.simpleblog.component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.simpleblog.exception.InvalidPostException;
import org.springframework.stereotype.Component;

/**
 * Fills the placeholders of a template's title, slug and hash tag patterns, see {@link TemplatePlaceholder} and
 * be/apispec.yaml, and checks the patterns a template is saved with. The date is the site's today (KST), from the {@code Clock}
 * and never the client's. A placeholder is replaced once, so what a nick name holds is never filled again; any other
 * {@code {...}} is left as written. Every fill answers null for a null pattern.
 */
@Component
public class TemplatePattern {

	/** The size of TB_POST_TEMPLATE.TITLE_PATTERN, VARCHAR(130) in be/db/TB_POST_TEMPLATE.sql. */
	static final int TITLE_PATTERN_MAX_LENGTH = 130;

	/** The size of TB_POST_TEMPLATE.SLUG_PATTERN, VARCHAR(200) in be/db/TB_POST_TEMPLATE.sql. */
	static final int SLUG_PATTERN_MAX_LENGTH = 200;

	private static final Pattern PLACEHOLDER = Pattern.compile("\\{([A-Za-z]+)}");

	/** A tag ends at a comma or whitespace, so a nick name keeps neither in a hash tag. */
	private static final Pattern TAG_SEPARATORS = Pattern.compile("[,\\s]+", Pattern.UNICODE_CHARACTER_CLASS);

	private final PostFieldRules fieldRules;

	private final Clock clock;

	public TemplatePattern(PostFieldRules fieldRules, Clock clock) {
		this.fieldRules = fieldRules;
		this.clock = clock;
	}

	/** The pattern to keep: null for none or a blank one. */
	public static String normalized(String pattern) {
		return pattern == null || pattern.isBlank() ? null : pattern;
	}

	/** The title of a new post, stripped, so an empty nick name leaves no space behind. */
	public String titleOf(String pattern, String nick) {
		return pattern == null ? null : filled(pattern, nick).strip();
	}

	/** The slug of a new post; {@code {author}} is not allowed in a slug pattern, so it never appears here. */
	public String slugOf(String pattern) {
		return pattern == null ? null : filled(pattern, "");
	}

	/** The hash tags of a new post, where the nick name is one tag: its whitespace and commas are removed. */
	public String hashTagsOf(String pattern, String nick) {
		String oneTag = TAG_SEPARATORS.matcher(Objects.requireNonNullElse(nick, "")).replaceAll("");
		return pattern == null ? null : filled(pattern, oneTag);
	}

	/**
	 * Checks the patterns of a template about to be saved, already {@link #normalized}: both fit their columns, the slug
	 * pattern has no {@code {author}}, and it fills with today's values to a slug the slug rule accepts.
	 */
	public void requireValid(String titlePattern, String slugPattern) {
		if (titlePattern != null && titlePattern.codePointCount(0, titlePattern.length()) > TITLE_PATTERN_MAX_LENGTH) {
			throw new InvalidPostException("titlePattern is too long: it is limited to " + TITLE_PATTERN_MAX_LENGTH);
		}
		if (slugPattern == null) {
			return;
		}
		if (slugPattern.length() > SLUG_PATTERN_MAX_LENGTH) {
			throw new InvalidPostException("slugPattern is too long: it is limited to " + SLUG_PATTERN_MAX_LENGTH);
		}
		if (slugPattern.contains(TemplatePlaceholder.AUTHOR.token())) {
			throw new InvalidPostException("slugPattern cannot hold " + TemplatePlaceholder.AUTHOR.token());
		}
		this.fieldRules.requireValidSlug(slugOf(slugPattern));
	}

	private String filled(String pattern, String nick) {
		LocalDate date = LocalDate.now(this.clock);
		String safeNick = Objects.requireNonNullElse(nick, "");
		return PLACEHOLDER.matcher(pattern)
			.replaceAll((found) -> Matcher.quoteReplacement(TemplatePlaceholder.named(found.group(1))
				.map((placeholder) -> placeholder.filledWith(date, safeNick))
				.orElse(found.group())));
	}

}
