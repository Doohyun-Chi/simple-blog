package com.simpleblog.dto;

import java.time.LocalDateTime;

import com.simpleblog.entity.Bookmark;

/** A bookmark as in be/apispec.yaml ({@code Bookmark}). {@code slug} is the stored form; the datetimes are the site's local time. */
public record BookmarkInfo(Long id, Long postId, String slug, String name, int order, LocalDateTime createdDate,
		LocalDateTime modifiedDate) {

	public static BookmarkInfo from(Bookmark bookmark) {
		return new BookmarkInfo(bookmark.id(), bookmark.postId(), bookmark.postSlug(), bookmark.name(), bookmark.sortOrder(),
				bookmark.createdAt(), bookmark.modifiedAt());
	}

}
