package com.simpleblog.dto;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.simpleblog.entity.PostStatus;

/**
 * One entry of the post list in be/apispec.yaml. {@code date} and {@code published} are the site's local time; the table
 * keeps UTC. {@code published} is null for a post never published, and written as null; so is {@code author}, the nick name
 * kept with the post, when there is none. {@code likes} is the number of likes and {@code liked} whether the requester likes
 * it. {@code thumbnail} and {@code excerpt} are the card data, left out of the JSON unless the card view asked for them (and a
 * post has an image).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PostSummary(Long id, String title, String slug, PostStatus status, LocalDateTime date,
		@JsonInclude(JsonInclude.Include.ALWAYS) LocalDateTime published, @JsonInclude(JsonInclude.Include.ALWAYS) String author,
		int likes, boolean liked, String thumbnail, String excerpt) {

	/** A summary as the list query reads it: no card data, and no likes until {@link #withLikes} adds them. */
	public PostSummary(Long id, String title, String slug, PostStatus status, LocalDateTime date, LocalDateTime published,
			String author) {
		this(id, title, slug, status, date, published, author, 0, false, null, null);
	}

	/** The summary as the query reads it, with the UTC times, in the site's local time. */
	public PostSummary inZone(ZoneId siteZone) {
		return new PostSummary(this.id, this.title, this.slug, this.status, local(this.date, siteZone), local(this.published, siteZone),
				this.author, this.likes, this.liked, this.thumbnail, this.excerpt);
	}

	/** The summary with the number of likes of its post, and whether the requester likes it. */
	public PostSummary withLikes(int likes, boolean liked) {
		return new PostSummary(this.id, this.title, this.slug, this.status, this.date, this.published, this.author, likes, liked,
				this.thumbnail, this.excerpt);
	}

	private static LocalDateTime local(LocalDateTime utc, ZoneId siteZone) {
		return utc == null ? null : utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(siteZone).toLocalDateTime();
	}

}
