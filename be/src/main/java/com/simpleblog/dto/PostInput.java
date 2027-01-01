package com.simpleblog.dto;

import java.util.List;

import com.simpleblog.entity.IntegrationType;
import com.simpleblog.entity.PostStatus;

/**
 * The request body of creating and updating a post in be/apispec.yaml. {@code slug} is as readers see it, not
 * percent-encoded; {@code status} is optional (draft or publish) and so is {@code hashTags}, the comma separated tags without #.
 * {@code replacedMedia} optionally names the images the edit replaced, deleted after the save once nothing refers to them.
 * {@code version} is the version the client read; an update requires it, a creation ignores it. {@code circleSlug} is the circle a
 * created post belongs to; an update takes none. {@code integrations} are the integrations connected to the post; null keeps them as they
 * are, an empty list removes them all (see PostIntegrations).
 * Any field may be null here because the JSON may omit it; the service rejects what is not allowed.
 */
public record PostInput(String title, String slug, String content, PostStatus status, String hashTags, List<String> replacedMedia,
		Long version, String circleSlug, List<IntegrationType> integrations) {

	/** The same input with another content: the comment links of a body are kept in step on every save. */
	public PostInput withContent(String other) {
		return new PostInput(title, slug, other, status, hashTags, replacedMedia, version, circleSlug, integrations);
	}

}
