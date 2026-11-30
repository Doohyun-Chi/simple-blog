package com.simpleblog.dto;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import com.simpleblog.entity.PostStatus;
import com.simpleblog.entity.PostTemplate;

/**
 * A template in the template list of be/apispec.yaml. {@code mine} tells whether the requester wrote it, {@code author} is the
 * nick name its author has set (null when none); {@code modified} is the site's local time, as in PostBody.
 */
public record TemplateSummary(String slug, String name, String purpose, PostStatus status, boolean mine, String author,
		LocalDateTime modified) {

	public static TemplateSummary from(PostTemplate template, long viewerId, String author, ZoneId siteZone) {
		LocalDateTime modified = template.modifiedAt().atOffset(ZoneOffset.UTC).atZoneSameInstant(siteZone).toLocalDateTime();
		return new TemplateSummary(template.slug(), template.name(), template.purpose(), template.status(),
				template.authorId() == viewerId, author, modified);
	}

}
