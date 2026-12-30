package com.simpleblog.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.simpleblog.entity.PostStatus;

/**
 * One entry of the post list in be/apispec.yaml. {@code date} and {@code published} are the site's local time, as the table keeps it. {@code published} is null for a post never published, and written as null; so is {@code author}, the nick name
 * kept with the post, when there is none. {@code likes} is the number of likes and {@code liked} whether the requester likes
 * it. {@code thumbnail} and {@code excerpt} are the card data, left out of the JSON unless the card view asked for them (and a
 * post has an image).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PostSummary(Long id, String title, String slug, PostStatus status, LocalDateTime date,
		@JsonInclude(JsonInclude.Include.ALWAYS) LocalDateTime published, @JsonInclude(JsonInclude.Include.ALWAYS) String author,
		int likes, boolean liked, String thumbnail, String excerpt, boolean canEdit) {

	/** A summary as the list query reads it: no card data, and no likes until {@link #withLikes} adds them. */
	public PostSummary(Long id, String title, String slug, PostStatus status, LocalDateTime date, LocalDateTime published,
			String author) {
		this(id, title, slug, status, date, published, author, 0, false, null, null, false);
	}

	/** A card as the card query reads it: the thumbnail as stored, no likes yet. */
	public PostSummary(Long id, String title, String slug, PostStatus status, LocalDateTime date, LocalDateTime published,
			String author, String thumbnail, String excerpt) {
		this(id, title, slug, status, date, published, author, 0, false, thumbnail, excerpt, false);
	}

	/** The summary with this thumbnail instead, such as the stored source made absolute. */
	public PostSummary withThumbnail(String thumbnail) {
		return new PostSummary(this.id, this.title, this.slug, this.status, this.date, this.published, this.author, this.likes,
				this.liked, thumbnail, this.excerpt, this.canEdit);
	}

	/** The summary marked as one the requester wrote, or not. */
	public PostSummary withCanEdit(boolean canEdit) {
		return new PostSummary(this.id, this.title, this.slug, this.status, this.date, this.published, this.author, this.likes,
				this.liked, this.thumbnail, this.excerpt, canEdit);
	}

	/** The summary with the number of likes of its post, and whether the requester likes it. */
	public PostSummary withLikes(int likes, boolean liked) {
		return new PostSummary(this.id, this.title, this.slug, this.status, this.date, this.published, this.author, likes, liked,
				this.thumbnail, this.excerpt, this.canEdit);
	}

}
