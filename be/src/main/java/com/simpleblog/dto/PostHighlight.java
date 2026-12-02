package com.simpleblog.dto;

import java.time.LocalDateTime;

/**
 * One highlight of be/apispec.yaml: the card of a published post with the number of its likes when it was cached. {@code author}
 * and {@code thumbnail} are written as null when there are none.
 */
public record PostHighlight(Long id, String title, String slug, LocalDateTime published, String author, int likes, String thumbnail,
		String excerpt) {

	/** The highlight of a post's card, with the likes it was ranked by. */
	public static PostHighlight of(PostSummary card, int likes) {
		return new PostHighlight(card.id(), card.title(), card.slug(), card.published(), card.author(), likes, card.thumbnail(),
				card.excerpt());
	}

}
