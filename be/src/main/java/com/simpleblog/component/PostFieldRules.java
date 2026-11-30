package com.simpleblog.component;

import java.util.regex.Pattern;

import com.simpleblog.exception.InvalidPostException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** The rules of be/apispec.yaml for the title, slug and hash tags of a row of TB_POST, whatever writes it. */
@Component
public class PostFieldRules {

	/** English letters, digits and '-' only; no space. */
	private static final Pattern SLUG = Pattern.compile("[A-Za-z0-9-]+");

	/** The size of TB_POST.HASH_TAGS, VARCHAR(200) in be/db/TB_POST.sql. */
	private static final int HASH_TAGS_MAX_LENGTH = 200;

	private final int titleMaxLength;

	private final int slugMaxLength;

	public PostFieldRules(@Value("${simpleblog.post.title.max-length}") int titleMaxLength,
			@Value("${simpleblog.post.slug.max-length}") int slugMaxLength) {
		this.titleMaxLength = titleMaxLength;
		this.slugMaxLength = slugMaxLength;
	}

	/** Checks a new slug against the slug rule and returns it, which is also its stored form. */
	public String requireValidSlug(String slug) {
		if (slug == null || !SLUG.matcher(slug).matches()) {
			throw new InvalidPostException("slug must be made of English letters, digits and '-' only");
		}
		if (slug.length() > this.slugMaxLength) {
			throw new InvalidPostException("slug is too long: it is limited to " + this.slugMaxLength);
		}
		return slug;
	}

	public void requireValidTitle(String title) {
		if (title == null || title.isBlank()) {
			throw new InvalidPostException("title must contain a non-whitespace character");
		}
		if (title.codePointCount(0, title.length()) > this.titleMaxLength) {
			throw new InvalidPostException("title is too long: it is limited to " + this.titleMaxLength);
		}
	}

	public void requireValidHashTags(String hashTags) {
		if (hashTags != null && hashTags.codePointCount(0, hashTags.length()) > HASH_TAGS_MAX_LENGTH) {
			throw new InvalidPostException("hashTags is too long: it is limited to " + HASH_TAGS_MAX_LENGTH);
		}
	}

}
