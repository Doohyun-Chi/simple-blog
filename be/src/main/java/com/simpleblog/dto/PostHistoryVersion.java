package com.simpleblog.dto;

import java.time.LocalDateTime;

import com.simpleblog.entity.PostStatus;

/** A post as it was at one saved version, as be/apispec.yaml's {@code PostHistoryVersion}; {@code saved} as in {@link PostHistoryEntry}. */
public record PostHistoryVersion(long version, PostStatus status, String title, String slug, String hashTags, String content,
		LocalDateTime saved) {

	public static PostHistoryVersion of(PostBackup backup, LocalDateTime saved) {
		return new PostHistoryVersion(backup.version(), backup.status(), backup.title(), backup.slug(), backup.hashTags(), backup.content(),
				saved);
	}

}
