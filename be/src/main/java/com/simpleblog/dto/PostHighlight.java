package com.simpleblog.dto;

import java.time.LocalDateTime;

/**
 * One highlight of be/apispec.yaml: the card of a published post with the number of its likes when it was cached. {@code author},
 * {@code thumbnail} and {@code excerpt} are written as null when there are none, or the post is not processed yet. The thumbnail is
 * as the post stores it until the service makes it absolute.
 */
public record PostHighlight(Long id, String title, String slug, LocalDateTime published, String author, int likes, String thumbnail,
		String excerpt) {

	/** The highlight with this thumbnail instead, such as the stored source made absolute. */
	public PostHighlight withThumbnail(String thumbnail) {
		return new PostHighlight(this.id, this.title, this.slug, this.published, this.author, this.likes, thumbnail, this.excerpt);
	}

}
