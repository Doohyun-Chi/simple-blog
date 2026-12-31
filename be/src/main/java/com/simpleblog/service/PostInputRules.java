package com.simpleblog.service;

import java.util.List;

import com.simpleblog.component.PostFieldRules;
import com.simpleblog.component.SlugEncoder;
import com.simpleblog.dto.PostInput;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.exception.InvalidPostException;
import com.simpleblog.exception.LinkedPostStatusException;
import org.springframework.stereotype.Component;

/**
 * Checks the input of creating and updating a post against be/apispec.yaml: the required fields and their limits, the version, the
 * status for its place, and the slug in the stored form.
 */
@Component
public class PostInputRules {

	/** The most slugs one save may name in PostInput.replacedMedia, as in be/apispec.yaml. */
	private static final int REPLACED_MEDIA_MAX = 100;

	private final SlugEncoder slugEncoder;

	private final PostFieldRules fieldRules;

	public PostInputRules(SlugEncoder slugEncoder, PostFieldRules fieldRules) {
		this.slugEncoder = slugEncoder;
		this.fieldRules = fieldRules;
	}

	public void requireVersion(PostInput input) {
		if (input.version() == null || input.version() < 0) {
			throw new InvalidPostException("version is required");
		}
	}

	/** The images the input names as replaced, none when it names none. Checked with the other fields; see requireValidFields. */
	public List<String> replacedMediaOf(PostInput input) {
		return input.replacedMedia() == null ? List.of() : input.replacedMedia();
	}

	/**
	 * Like {@link #storedSlugOf}, except that a body slug equal to the path slug keeps the slug as it is stored without the
	 * slug rules, so a row migrated from WordPress with an underscore or non-ASCII characters in its slug can still be updated.
	 */
	public String storedSlugOfUpdate(String pathSlug, PostInput input) {
		if (input.slug() == null || !this.slugEncoder.encode(input.slug()).equals(this.slugEncoder.encode(pathSlug))) {
			return storedSlugOf(input);
		}
		requireValidFields(input);
		return this.slugEncoder.encode(pathSlug);
	}

	/** Checks the input against be/apispec.yaml and returns the slug in the stored form. */
	public String storedSlugOf(PostInput input) {
		requireValidFields(input);
		return this.fieldRules.requireValidSlug(input.slug());
	}

	public void requireValidFields(PostInput input) {
		this.fieldRules.requireValidTitle(input.title());
		this.fieldRules.requireValidHashTags(input.hashTags());
		requireValidStatus(input.status());
		if (replacedMediaOf(input).size() > REPLACED_MEDIA_MAX) {
			throw new InvalidPostException("replacedMedia names too many images: it is limited to " + REPLACED_MEDIA_MAX);
		}
		if (input.content() == null) {
			throw new InvalidPostException("content is required");
		}
	}

	/** The web API may set draft, publish or private; the place of the post is checked by {@link #requireStatusFitsPlace}. */
	private static void requireValidStatus(PostStatus status) {
		if (status != null && !status.settable()) {
			throw new InvalidPostException("status must be draft, publish or private");
		}
	}

	/** A status the place of a new post does not allow is refused with 409, see {@link PostStatus#fitsPlace}. */
	public static void requireStatusFitsPlace(PostInput input) {
		if (input.status() != null && !input.status().fitsPlace(input.circleSlug() != null)) {
			throw new LinkedPostStatusException("The status " + input.status().code() + " does not fit the place of the post");
		}
	}

}
