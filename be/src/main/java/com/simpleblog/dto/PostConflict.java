package com.simpleblog.dto;

import java.time.LocalDateTime;
import java.util.Objects;

import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostSource;

/** The latest post as be/apispec.yaml's {@code PostConflict}, answered with the 409 of a save that carried an out of date version. */
public record PostConflict(long version, String title, String content, String hashTags, LocalDateTime modified,
		PostSource modifiedSource) {

	public static PostConflict from(Post post) {
		return new PostConflict(post.version(), post.title(), post.content(), Objects.requireNonNullElse(post.hashTags(), ""),
				post.modifiedAt(), post.modifiedSource());
	}

}
