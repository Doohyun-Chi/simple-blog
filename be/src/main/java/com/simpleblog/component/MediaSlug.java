package com.simpleblog.component;

import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import com.simpleblog.exception.InvalidMediaException;
import org.springframework.stereotype.Component;

/**
 * Builds the readable, unique slug of an image from its file name: English letters, digits and '-' plus a suffix. A slug
 * the writer chose is used as it is, once it follows the rule of be/apispec.yaml ({@code MediaUpload.slug}).
 */
@Component
public class MediaSlug {

	private static final int BASE_MAX_LENGTH = 100;

	private static final int SUFFIX_LENGTH = 8;

	private static final Pattern CHOSEN = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

	/** What joins an image's slug and the slug of the template it was copied for. */
	private static final String BY = "-by-";

	/** What joins an image's slug and the slug of the post it was copied for. */
	private static final String IN = "-in-";

	public String chosen(String slug) {
		if (slug.length() > BASE_MAX_LENGTH || !CHOSEN.matcher(slug).matches()) {
			throw new InvalidMediaException("slug must be lower case English letters, digits and '-', up to " + BASE_MAX_LENGTH + " characters");
		}
		return slug;
	}

	public String of(String fileName) {
		return suffixed(baseOf(fileName));
	}

	/** The slug with a random suffix, for one that is taken already. */
	public String suffixed(String slug) {
		return slug + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, SUFFIX_LENGTH);
	}

	/** The slug of the copy of an image for a template: {@code {slug}-by-{template slug}}. */
	public String copiedForTemplate(String slug, String templateSlug) {
		return joined(slug, BY + templateSlug);
	}

	/**
	 * The slug of the copy of a template's image for a new post: {@code {existing}-in-{post slug}}, where {@code {existing}} is
	 * the image's slug before its last {@code -by-}, or the whole slug when it has none.
	 */
	public String copiedForPost(String slug, String postSlug) {
		int by = slug.lastIndexOf(BY);
		return joined(by > 0 ? slug.substring(0, by) : slug, IN + postSlug);
	}

	/** The two joined in lowercase, the first cut so the whole fits the length of a chosen slug, and no '-' left at the end. */
	private static String joined(String base, String tail) {
		String lower = tail.toLowerCase(Locale.ROOT);
		String kept = base.substring(0, Math.max(1, Math.min(base.length(), BASE_MAX_LENGTH - lower.length())));
		String slug = kept + lower;
		return (slug.length() > BASE_MAX_LENGTH ? slug.substring(0, BASE_MAX_LENGTH) : slug).replaceAll("-+$", "");
	}

	private String baseOf(String fileName) {
		String name = fileName == null ? "" : fileName.substring(Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\')) + 1);
		int dot = name.lastIndexOf('.');
		String base = (dot > 0 ? name.substring(0, dot) : name).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
		base = base.replaceAll("^-+|-+$", "");
		base = base.length() > BASE_MAX_LENGTH ? base.substring(0, BASE_MAX_LENGTH).replaceAll("-+$", "") : base;
		return base.isEmpty() ? "media" : base;
	}

}
