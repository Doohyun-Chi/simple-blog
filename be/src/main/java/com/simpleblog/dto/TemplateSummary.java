package com.simpleblog.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.simpleblog.entity.IntegrationType;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.entity.PostTemplate;

/**
 * A template in the template list of be/apispec.yaml. {@code mine} tells whether the requester wrote it, {@code author} is the
 * nick name its author has set (null when none); {@code startTitle} and {@code startSlug} are the patterns filled for a post
 * the requester starts today (null without a pattern); {@code modified} is the site's local time, as in PostBody. {@code integrations}
 * are those the template connects, which a post started from it gets as a copy; empty when none.
 */
public record TemplateSummary(String slug, String name, String purpose, PostStatus status, boolean mine, String author,
		String titlePattern, String slugPattern, String startTitle, String startSlug, LocalDateTime modified,
		List<IntegrationType> integrations) {

	public static TemplateSummary from(PostTemplate template, long viewerId, String author, String startTitle, String startSlug,
			List<IntegrationType> integrations) {
		return new TemplateSummary(template.slug(), template.name(), template.purpose(), template.status(),
				template.authorId() == viewerId, author, template.titlePattern(), template.slugPattern(), startTitle, startSlug,
				template.modifiedAt(), integrations);
	}

}
