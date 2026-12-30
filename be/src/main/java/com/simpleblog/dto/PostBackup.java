package com.simpleblog.dto;

import java.time.Instant;
import java.util.Objects;

import com.simpleblog.config.ClockConfig;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostSource;
import com.simpleblog.entity.PostStatus;

/**
 * A post as one save left it, the content of a history file. {@code modifiedAt} (UTC) and {@code modifiedSource} are kept for
 * reference only: the time a reader sees is the timestamp of the file, and the status and the version are in its name too.
 * {@code hashTags} is empty when the row has none; {@code modifiedSource} is null for a row saved before it was recorded.
 * {@code modifiedBy} is the user who made the save, null for a row saved before it was recorded.
 */
public record PostBackup(long version, PostStatus status, String title, String slug, String hashTags, String content,
		Instant modifiedAt, PostSource modifiedSource, Long modifiedBy) {

	public static PostBackup from(Post post) {
		return new PostBackup(post.version(), post.status(), post.title(), post.slug(), Objects.requireNonNullElse(post.hashTags(), ""),
				post.content(), post.modifiedAt().atZone(ClockConfig.SITE_ZONE).toInstant(), post.modifiedSource(), post.modifiedUserId());
	}

}
