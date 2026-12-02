package com.simpleblog.dto;

import java.time.LocalDateTime;

import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostSource;

/** The version of a post, when it was last modified and where from, as be/apispec.yaml's {@code PostVersion}. */
public record PostVersion(long version, LocalDateTime modified, PostSource modifiedSource) {

	public static PostVersion from(Post post) {
		return new PostVersion(post.version(), post.modifiedAt(), post.modifiedSource());
	}

}
