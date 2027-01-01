package com.simpleblog.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import com.simpleblog.entity.IntegrationType;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostSource;

/** The latest post as be/apispec.yaml's {@code PostConflict}, answered with the 409 of a save that carried an out of date version. */
public record PostConflict(long version, String title, String content, String hashTags, LocalDateTime modified,
		PostSource modifiedSource, List<IntegrationType> integrations) {

	/** The latest post with its integrations, so a client that reads the latest post has them too. */
	public static PostConflict from(Post post, List<IntegrationType> integrations) {
		return new PostConflict(post.version(), post.title(), post.content(), Objects.requireNonNullElse(post.hashTags(), ""),
				post.modifiedAt(), post.modifiedSource(), integrations);
	}

}
